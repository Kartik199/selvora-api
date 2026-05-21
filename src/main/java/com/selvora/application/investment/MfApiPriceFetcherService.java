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
public class MfApiPriceFetcherService {

    private static final String MF_API_BASE = "https://api.mfapi.in/mf";

    private final RestClient restClient;

    public MfApiPriceFetcherService() {
        this.restClient = RestClient.builder()
                .baseUrl(MF_API_BASE)
                .build();
    }

    public Optional<BigDecimal> fetchLatestNav(String schemeCode) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> response = restClient.get()
                    .uri("/{schemeCode}/latest", schemeCode)
                    .retrieve()
                    .body(Map.class);

            if (response == null) {
                return Optional.empty();
            }

            @SuppressWarnings("unchecked")
            List<Map<String, String>> data = (List<Map<String, String>>) response.get("data");
            if (data == null || data.isEmpty()) {
                return Optional.empty();
            }

            String nav = data.get(0).get("nav");
            return Optional.of(new BigDecimal(nav));
        } catch (Exception e) {
            log.warn("Failed to fetch NAV for scheme {}: {}", schemeCode, e.getMessage());
            return Optional.empty();
        }
    }
}
