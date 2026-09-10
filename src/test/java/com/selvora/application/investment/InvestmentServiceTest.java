package com.selvora.application.investment;

import com.selvora.domain.investment.Asset;
import com.selvora.domain.investment.AssetRepository;
import com.selvora.domain.investment.InvestmentLot;
import com.selvora.domain.investment.InvestmentLotRepository;
import com.selvora.domain.investment.PriceHistory;
import com.selvora.domain.investment.PriceHistoryRepository;
import com.selvora.presentation.dto.investment.LotResponse;
import com.selvora.presentation.dto.investment.PortfolioResponse;
import com.selvora.presentation.dto.investment.RecordLotRequest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class InvestmentServiceTest {

    @Mock private AssetRepository assetRepository;
    @Mock private InvestmentLotRepository lotRepository;
    @Mock private PriceHistoryRepository priceHistoryRepository;

    @InjectMocks
    private InvestmentService investmentService;

    private final Long userId = 1L;
    private final Long assetId = 10L;

    private Asset testAsset() {
        return Asset.builder().id(assetId).ownerId(userId).name("Test Fund")
                .type(Asset.AssetType.EQUITY).build();
    }

    private InvestmentLot buyLot(BigDecimal units, BigDecimal costPerUnit) {
        return InvestmentLot.builder().ownerId(userId).asset(testAsset())
                .lotType(InvestmentLot.LotType.BUY).units(units).costPerUnit(costPerUnit)
                .acquisitionDate(LocalDate.of(2024, 1, 1)).build();
    }

    private RecordLotRequest lotRequest(String lotType, BigDecimal units, BigDecimal costPerUnit) {
        RecordLotRequest request = new RecordLotRequest();
        request.setAssetId(assetId);
        request.setLotType(lotType);
        request.setUnits(units);
        request.setCostPerUnit(costPerUnit);
        request.setAcquisitionDate(LocalDate.of(2025, 1, 1));
        return request;
    }

    @Test
    void recordLot_buy_storesClientSuppliedCostPerUnitUnchanged() {
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.save(any(InvestmentLot.class))).thenAnswer(inv -> inv.getArgument(0));

        LotResponse response = investmentService.recordLot(userId,
                lotRequest("BUY", new BigDecimal("100"), new BigDecimal("65.50")));

        assertEquals(0, response.getCostPerUnit().compareTo(new BigDecimal("65.50")));
        // BUY doesn't need the weighted-average lookup — only SELL should trigger it.
        verify(lotRepository, never()).findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(any(), any());
    }

    @Test
    void recordLot_sell_ignoresClientCostPerUnit_usesWeightedAverageInstead() {
        // Two BUY lots at different costs: 100 units @ 60, 100 units @ 80 -> weighted avg 70.00
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId))
                .thenReturn(List.of(
                        buyLot(new BigDecimal("100"), new BigDecimal("60")),
                        buyLot(new BigDecimal("100"), new BigDecimal("80"))
                ));
        when(lotRepository.save(any(InvestmentLot.class))).thenAnswer(inv -> inv.getArgument(0));

        // Client deliberately sends a wrong/irrelevant cost — must be ignored.
        LotResponse response = investmentService.recordLot(userId,
                lotRequest("SELL", new BigDecimal("50"), new BigDecimal("999.99")));

        assertEquals(0, response.getCostPerUnit().compareTo(new BigDecimal("70.0000")));
    }

    @Test
    void recordLot_sell_exceedingHoldings_throws() {
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId))
                .thenReturn(List.of(buyLot(new BigDecimal("50"), new BigDecimal("60"))));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                investmentService.recordLot(userId, lotRequest("SELL", new BigDecimal("100"), new BigDecimal("60"))));
        assertTrue(ex.getMessage().contains("only 50"));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void recordLot_sell_withNoHoldings_throws() {
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId))
                .thenReturn(List.of());

        assertThrows(IllegalArgumentException.class, () ->
                investmentService.recordLot(userId, lotRequest("SELL", new BigDecimal("10"), new BigDecimal("60"))));
        verify(lotRepository, never()).save(any());
    }

    @Test
    void recordLot_sell_exactlyAllHoldings_succeeds() {
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId))
                .thenReturn(List.of(buyLot(new BigDecimal("50"), new BigDecimal("60"))));
        when(lotRepository.save(any(InvestmentLot.class))).thenAnswer(inv -> inv.getArgument(0));

        LotResponse response = investmentService.recordLot(userId,
                lotRequest("SELL", new BigDecimal("50"), new BigDecimal("999")));

        assertEquals(0, response.getCostPerUnit().compareTo(new BigDecimal("60.0000")));
    }

    @Test
    void recordLot_sell_afterPriorPartialSell_computesCorrectRemainingWeightedAverage() {
        // BUY 100 @ 60, SELL 40 @ (whatever was computed then, doesn't matter here) ->
        // remaining net units = 60, but totalCost tracking must still reflect only the
        // BUY lot's cost since the prior SELL's stored costPerUnit is itself a weighted
        // average that correctly nets out of totalCost.
        when(assetRepository.findById(assetId)).thenReturn(Optional.of(testAsset()));
        when(lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId))
                .thenReturn(List.of(
                        buyLot(new BigDecimal("100"), new BigDecimal("60")),
                        InvestmentLot.builder().ownerId(userId).asset(testAsset())
                                .lotType(InvestmentLot.LotType.SELL).units(new BigDecimal("40"))
                                .costPerUnit(new BigDecimal("60.0000"))
                                .acquisitionDate(LocalDate.of(2024, 6, 1)).build()
                ));
        when(lotRepository.save(any(InvestmentLot.class))).thenAnswer(inv -> inv.getArgument(0));

        LotResponse response = investmentService.recordLot(userId,
                lotRequest("SELL", new BigDecimal("20"), new BigDecimal("1")));

        // netUnits = 100 - 40 = 60, totalCost = 6000 - 2400 = 3600 -> avg = 60.00
        assertEquals(0, response.getCostPerUnit().compareTo(new BigDecimal("60.0000")));
    }

    @Test
    void getPortfolio_batchesLatestPriceLookup_oneQueryForAllHeldAssets() {
        Long asset2Id = 20L;
        Asset asset1 = testAsset();
        Asset asset2 = Asset.builder().id(asset2Id).ownerId(userId).name("Second Fund").type(Asset.AssetType.EQUITY).build();

        InvestmentLot lot1 = InvestmentLot.builder().ownerId(userId).asset(asset1)
                .lotType(InvestmentLot.LotType.BUY).units(new BigDecimal("100")).costPerUnit(new BigDecimal("60"))
                .acquisitionDate(LocalDate.of(2024, 1, 1)).build();
        InvestmentLot lot2 = InvestmentLot.builder().ownerId(userId).asset(asset2)
                .lotType(InvestmentLot.LotType.BUY).units(new BigDecimal("50")).costPerUnit(new BigDecimal("40"))
                .acquisitionDate(LocalDate.of(2024, 1, 1)).build();

        when(lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId)).thenReturn(List.of(lot1, lot2));

        PriceHistory price1 = PriceHistory.builder().asset(asset1).priceDate(LocalDate.of(2025, 1, 1))
                .price(new BigDecimal("70")).source(PriceHistory.PriceSource.MANUAL).build();
        when(priceHistoryRepository.findLatestPricesForAssets(anyList())).thenReturn(List.of(price1));

        PortfolioResponse portfolio = investmentService.getPortfolio(userId);

        assertEquals(2, portfolio.getHoldings().size());
        // Exactly one batched call — never the old per-asset lookup.
        verify(priceHistoryRepository, times(1)).findLatestPricesForAssets(anyList());
        verify(priceHistoryRepository, never()).findTopByAssetIdOrderByPriceDateDesc(any());
    }

    @Test
    void getPortfolio_assetWithNoPriceHistory_showsNullCurrentValueWithoutError() {
        Asset asset1 = testAsset();
        InvestmentLot lot1 = InvestmentLot.builder().ownerId(userId).asset(asset1)
                .lotType(InvestmentLot.LotType.BUY).units(new BigDecimal("100")).costPerUnit(new BigDecimal("60"))
                .acquisitionDate(LocalDate.of(2024, 1, 1)).build();

        when(lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId)).thenReturn(List.of(lot1));
        when(priceHistoryRepository.findLatestPricesForAssets(anyList())).thenReturn(List.of());

        PortfolioResponse portfolio = investmentService.getPortfolio(userId);

        assertEquals(1, portfolio.getHoldings().size());
        assertNull(portfolio.getHoldings().get(0).getCurrentPrice());
        assertNull(portfolio.getHoldings().get(0).getCurrentValue());
    }

    @Test
    void getPortfolio_noHoldings_skipsPriceLookupEntirely() {
        when(lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId)).thenReturn(List.of());

        PortfolioResponse portfolio = investmentService.getPortfolio(userId);

        assertEquals(0, portfolio.getHoldings().size());
        verify(priceHistoryRepository, never()).findLatestPricesForAssets(anyList());
    }
}
