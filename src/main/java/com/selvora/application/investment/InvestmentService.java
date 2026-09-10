package com.selvora.application.investment;

import com.selvora.domain.investment.*;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.investment.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class InvestmentService {

    private final AssetRepository assetRepository;
    private final InvestmentLotRepository lotRepository;
    private final PriceHistoryRepository priceHistoryRepository;

    @Transactional
    public AssetResponse createAsset(Long userId, CreateAssetRequest request) {
        if (assetRepository.existsByOwnerIdAndNameAndType(userId, request.getName(),
                Asset.AssetType.valueOf(request.getType()))) {
            throw new IllegalArgumentException("Asset with this name and type already exists");
        }
        Asset asset = Asset.builder()
                .ownerId(userId)
                .name(request.getName())
                .symbol(request.getSymbol())
                .isin(request.getIsin())
                .type(Asset.AssetType.valueOf(request.getType()))
                .mfSchemeCode(request.getMfSchemeCode())
                .description(request.getDescription())
                .build();
        Asset saved = assetRepository.save(asset);
        log.info("Asset created: {} ({}) for user {}", saved.getName(), saved.getId(), userId);
        return AssetResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> getAssets(Long userId) {
        return assetRepository.findByOwnerId(userId).stream()
                .map(AssetResponse::from)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AssetResponse getAsset(Long userId, Long assetId) {
        Asset asset = requireOwnedAsset(userId, assetId);
        return AssetResponse.from(asset);
    }

    @Transactional
    public LotResponse recordLot(Long userId, RecordLotRequest request) {
        Asset asset = requireOwnedAsset(userId, request.getAssetId());

        InvestmentLot.LotType lotType = InvestmentLot.LotType.valueOf(request.getLotType());
        BigDecimal costPerUnit = lotType == InvestmentLot.LotType.SELL
                ? resolveSellCostBasis(userId, request.getAssetId(), request.getUnits())
                : request.getCostPerUnit();

        InvestmentLot lot = InvestmentLot.builder()
                .ownerId(userId)
                .asset(asset)
                .lotType(lotType)
                .units(request.getUnits())
                .costPerUnit(costPerUnit)
                .acquisitionDate(request.getAcquisitionDate())
                .transactionId(request.getTransactionId())
                .notes(request.getNotes())
                .build();

        InvestmentLot saved = lotRepository.save(lot);
        log.info("Lot recorded: {} {} units of asset {} for user {}",
                saved.getLotType(), saved.getUnits(), asset.getName(), userId);
        return LotResponse.from(saved);
    }

    // A SELL lot's costPerUnit is the cost basis being removed from the holding (see
    // getPortfolio() below, which subtracts units * costPerUnit from totalCost) — it must
    // reflect the actual weighted-average acquisition cost, not whatever the client sends,
    // since the client has no reliable way to know that figure. Also rejects selling more
    // than is currently held: previously an over-sell wasn't validated at all, and
    // getPortfolio() silently drops any asset whose net units end up <= 0, so an over-sell
    // just made the asset vanish from the portfolio instead of surfacing an error.
    private BigDecimal resolveSellCostBasis(Long userId, Long assetId, BigDecimal sellUnits) {
        List<InvestmentLot> existingLots =
                lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId);

        BigDecimal netUnits = BigDecimal.ZERO;
        BigDecimal totalCost = BigDecimal.ZERO;
        for (InvestmentLot lot : existingLots) {
            if (lot.getLotType() == InvestmentLot.LotType.BUY) {
                netUnits = netUnits.add(lot.getUnits());
                totalCost = totalCost.add(lot.getUnits().multiply(lot.getCostPerUnit()));
            } else {
                netUnits = netUnits.subtract(lot.getUnits());
                totalCost = totalCost.subtract(lot.getUnits().multiply(lot.getCostPerUnit()));
            }
        }

        if (netUnits.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Cannot sell: no holdings for this asset");
        }
        if (sellUnits.compareTo(netUnits) > 0) {
            throw new IllegalArgumentException(
                    "Cannot sell " + sellUnits + " units: only " + netUnits + " currently held");
        }

        return totalCost.divide(netUnits, 4, RoundingMode.HALF_UP);
    }

    @Transactional(readOnly = true)
    public List<LotResponse> getLots(Long userId, Long assetId) {
        List<InvestmentLot> lots = assetId != null
                ? lotRepository.findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(userId, assetId)
                : lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId);
        return lots.stream().map(LotResponse::from).collect(Collectors.toList());
    }

    @Transactional
    public void updatePrice(Long userId, UpdatePriceRequest request) {
        requireOwnedAsset(userId, request.getAssetId());

        if (priceHistoryRepository.existsByAssetIdAndPriceDate(request.getAssetId(), request.getPriceDate())) {
            throw new IllegalArgumentException("Price already exists for this asset on " + request.getPriceDate());
        }

        PriceHistory price = PriceHistory.builder()
                .asset(assetRepository.getReferenceById(request.getAssetId()))
                .priceDate(request.getPriceDate())
                .price(request.getPrice())
                .source(PriceHistory.PriceSource.MANUAL)
                .build();
        priceHistoryRepository.save(price);
        log.info("Price updated for asset {} on {}: {}", request.getAssetId(), request.getPriceDate(), request.getPrice());
    }

    @Transactional(readOnly = true)
    public PortfolioResponse getPortfolio(Long userId) {
        List<InvestmentLot> lots = lotRepository.findByOwnerIdOrderByAcquisitionDateAsc(userId);

        Map<Long, List<InvestmentLot>> byAsset = lots.stream()
                .collect(Collectors.groupingBy(l -> l.getAsset().getId()));

        Map<Long, PriceHistory> latestPriceByAsset = byAsset.isEmpty()
                ? Map.of()
                : priceHistoryRepository.findLatestPricesForAssets(new ArrayList<>(byAsset.keySet())).stream()
                        .collect(Collectors.toMap(ph -> ph.getAsset().getId(), ph -> ph));

        List<PortfolioResponse.HoldingResponse> holdings = new ArrayList<>();
        BigDecimal totalInvested = BigDecimal.ZERO;
        BigDecimal totalCurrentValue = BigDecimal.ZERO;

        for (Map.Entry<Long, List<InvestmentLot>> entry : byAsset.entrySet()) {
            Long assetId = entry.getKey();
            List<InvestmentLot> assetLots = entry.getValue();
            InvestmentLot firstLot = assetLots.get(0);

            BigDecimal netUnits = BigDecimal.ZERO;
            BigDecimal totalCost = BigDecimal.ZERO;

            for (InvestmentLot lot : assetLots) {
                if (lot.getLotType() == InvestmentLot.LotType.BUY) {
                    netUnits = netUnits.add(lot.getUnits());
                    totalCost = totalCost.add(lot.getUnits().multiply(lot.getCostPerUnit()));
                } else {
                    netUnits = netUnits.subtract(lot.getUnits());
                    totalCost = totalCost.subtract(lot.getUnits().multiply(lot.getCostPerUnit()));
                }
            }

            if (netUnits.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }

            BigDecimal avgCost = totalCost.divide(netUnits, 4, RoundingMode.HALF_UP);

            BigDecimal currentPrice = null;
            java.time.LocalDate currentPriceDate = null;
            BigDecimal currentValue = null;
            BigDecimal gainLoss = null;
            BigDecimal gainLossPercent = null;

            PriceHistory latestPrice = latestPriceByAsset.get(assetId);
            if (latestPrice != null) {
                currentPrice = latestPrice.getPrice();
                currentPriceDate = latestPrice.getPriceDate();
                currentValue = netUnits.multiply(currentPrice).setScale(2, RoundingMode.HALF_UP);
                gainLoss = currentValue.subtract(totalCost).setScale(2, RoundingMode.HALF_UP);
                if (totalCost.compareTo(BigDecimal.ZERO) != 0) {
                    gainLossPercent = gainLoss.divide(totalCost, 4, RoundingMode.HALF_UP)
                            .multiply(BigDecimal.valueOf(100))
                            .setScale(2, RoundingMode.HALF_UP);
                }
            }

            holdings.add(PortfolioResponse.HoldingResponse.builder()
                    .assetId(assetId)
                    .assetName(firstLot.getAsset().getName())
                    .assetSymbol(firstLot.getAsset().getSymbol())
                    .assetType(firstLot.getAsset().getType().name())
                    .totalUnits(netUnits)
                    .averageCostPerUnit(avgCost)
                    .totalInvested(totalCost.setScale(2, RoundingMode.HALF_UP))
                    .currentPrice(currentPrice)
                    .currentPriceDate(currentPriceDate)
                    .currentValue(currentValue)
                    .gainLoss(gainLoss)
                    .gainLossPercent(gainLossPercent)
                    .build());

            totalInvested = totalInvested.add(totalCost);
            if (currentValue != null) {
                totalCurrentValue = totalCurrentValue.add(currentValue);
            }
        }

        BigDecimal totalGainLoss = totalCurrentValue.subtract(totalInvested).setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalGainLossPercent = null;
        if (totalInvested.compareTo(BigDecimal.ZERO) != 0) {
            totalGainLossPercent = totalGainLoss.divide(totalInvested, 4, RoundingMode.HALF_UP)
                    .multiply(BigDecimal.valueOf(100))
                    .setScale(2, RoundingMode.HALF_UP);
        }

        return PortfolioResponse.builder()
                .userId(userId)
                .totalInvested(totalInvested.setScale(2, RoundingMode.HALF_UP))
                .totalCurrentValue(totalCurrentValue.setScale(2, RoundingMode.HALF_UP))
                .totalGainLoss(totalGainLoss)
                .totalGainLossPercent(totalGainLossPercent)
                .holdings(holdings)
                .build();
    }

    // Called by PriceScheduler — no ownership check, operates on all MF assets
    @Transactional
    public void saveNavPrice(Long assetId, java.time.LocalDate priceDate, BigDecimal price) {
        if (!priceHistoryRepository.existsByAssetIdAndPriceDate(assetId, priceDate)) {
            PriceHistory ph = PriceHistory.builder()
                    .asset(assetRepository.getReferenceById(assetId))
                    .priceDate(priceDate)
                    .price(price)
                    .source(PriceHistory.PriceSource.MF_API)
                    .build();
            priceHistoryRepository.save(ph);
            log.debug("Saved MF NAV for asset {} on {}: {}", assetId, priceDate, price);
        }
    }

    private Asset requireOwnedAsset(Long userId, Long assetId) {
        Asset asset = assetRepository.findById(assetId)
                .orElseThrow(() -> new IllegalArgumentException("Asset not found: " + assetId));
        if (!asset.getOwnerId().equals(userId)) {
            throw new UnauthorizedException("Access denied to asset");
        }
        return asset;
    }
}
