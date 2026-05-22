package com.selvora.application.investment;

import com.selvora.domain.investment.Asset;
import com.selvora.domain.investment.AssetRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class PriceScheduler {

    private final AssetRepository assetRepository;
    private final MfApiPriceFetcherService mfApiPriceFetcherService;
    private final YahooFinancePriceFetcherService yahooFinancePriceFetcherService;
    private final InvestmentService investmentService;

    // MF NAVs published after market close — 8:30 PM IST = 15:00 UTC, weekdays only
    @Scheduled(cron = "0 0 15 * * MON-FRI", zone = "UTC")
    public void fetchMutualFundNavs() {
        List<Asset> mfAssets = assetRepository.findByTypeAndMfSchemeCodeIsNotNull(Asset.AssetType.MUTUAL_FUND);
        log.info("Scheduled NAV fetch for {} mutual fund assets", mfAssets.size());

        LocalDate today = LocalDate.now();
        int updated = 0;

        for (Asset asset : mfAssets) {
            Optional<BigDecimal> nav = mfApiPriceFetcherService.fetchLatestNav(asset.getMfSchemeCode());
            if (nav.isPresent()) {
                investmentService.saveNavPrice(asset.getId(), today, nav.get());
                updated++;
            }
        }

        log.info("MF NAV fetch complete: {}/{} assets updated", updated, mfAssets.size());
    }

    // NSE closes 3:30 PM IST — fetch equity/ETF prices at 4:00 PM IST = 10:30 UTC, weekdays only
    // Symbol format for Indian exchanges: RELIANCE.NS (NSE), RELIANCE.BO (BSE)
    @Scheduled(cron = "0 30 10 * * MON-FRI", zone = "UTC")
    public void fetchEquityAndEtfPrices() {
        List<Asset> assets = assetRepository.findByTypeInAndSymbolIsNotNull(
                List.of(Asset.AssetType.EQUITY, Asset.AssetType.ETF, Asset.AssetType.GOLD));
        log.info("Scheduled price fetch for {} equity/ETF/gold assets", assets.size());

        LocalDate today = LocalDate.now();
        int updated = 0;

        for (Asset asset : assets) {
            Optional<BigDecimal> price = yahooFinancePriceFetcherService.fetchLatestPrice(asset.getSymbol());
            if (price.isPresent()) {
                investmentService.saveNavPrice(asset.getId(), today, price.get());
                updated++;
            }
        }

        log.info("Equity/ETF price fetch complete: {}/{} assets updated", updated, assets.size());
    }
}
