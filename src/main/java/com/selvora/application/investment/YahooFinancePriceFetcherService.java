package com.selvora.application.investment;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Slf4j
@Service
public class YahooFinancePriceFetcherService {

    private static final String YF_BASE = "https://query1.finance.yahoo.com/v8/finance/chart";

    private final RestClient restClient;

    public YahooFinancePriceFetcherService() {
        this.restClient = RestClient.builder()
                .baseUrl(YF_BASE)
                .defaultHeader("User-Agent", "Mozilla/5.0")
                .defaultHeader("Accept", "application/json")
                .build();
    }

    public Optional<BigDecimal> fetchLatestPrice(String symbol) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get()
                    .uri("/{symbol}?interval=1d&range=1d", symbol)
                    .retrieve()
                    .body(Map.class);

            if (response == null) return Optional.empty();

            @SuppressWarnings("unchecked")
            Map<String, Object> chart = (Map<String, Object>) response.get("chart");
            if (chart == null) return Optional.empty();

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> results = (List<Map<String, Object>>) chart.get("result");
            if (results == null || results.isEmpty()) return Optional.empty();

            @SuppressWarnings("unchecked")
            Map<String, Object> meta = (Map<String, Object>) results.get(0).get("meta");
            if (meta == null) return Optional.empty();

            Object price = meta.get("regularMarketPrice");
            if (price == null) return Optional.empty();

            return Optional.of(new BigDecimal(price.toString()));
        } catch (Exception e) {
            log.warn("Failed to fetch price for symbol {}: {}", symbol, e.getMessage());
            return Optional.empty();
        }
    }
}
