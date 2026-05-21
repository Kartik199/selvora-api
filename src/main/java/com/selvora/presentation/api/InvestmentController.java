package com.selvora.presentation.api;

import com.selvora.application.investment.InvestmentService;
import com.selvora.infrastructure.exception.UnauthorizedException;
import com.selvora.presentation.dto.investment.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/investments")
@Slf4j
@RequiredArgsConstructor
public class InvestmentController {

    private final InvestmentService investmentService;

    private Long extractUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal() == null) {
            throw new UnauthorizedException("Unauthorized: valid JWT token required");
        }
        return (Long) auth.getPrincipal();
    }

    @PostMapping("/assets")
    public ResponseEntity<AssetResponse> createAsset(@Valid @RequestBody CreateAssetRequest request) {
        Long userId = extractUserId();
        AssetResponse asset = investmentService.createAsset(userId, request);
        log.info("Created asset {} for user {}", asset.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(asset);
    }

    @GetMapping("/assets")
    public ResponseEntity<List<AssetResponse>> getAssets() {
        Long userId = extractUserId();
        return ResponseEntity.ok(investmentService.getAssets(userId));
    }

    @GetMapping("/assets/{assetId}")
    public ResponseEntity<AssetResponse> getAsset(@PathVariable Long assetId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(investmentService.getAsset(userId, assetId));
    }

    @PostMapping("/lots")
    public ResponseEntity<LotResponse> recordLot(@Valid @RequestBody RecordLotRequest request) {
        Long userId = extractUserId();
        LotResponse lot = investmentService.recordLot(userId, request);
        log.info("Recorded lot {} for user {}", lot.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(lot);
    }

    @GetMapping("/lots")
    public ResponseEntity<List<LotResponse>> getLots(
            @RequestParam(required = false) Long assetId) {
        Long userId = extractUserId();
        return ResponseEntity.ok(investmentService.getLots(userId, assetId));
    }

    @PostMapping("/prices")
    public ResponseEntity<Void> updatePrice(@Valid @RequestBody UpdatePriceRequest request) {
        Long userId = extractUserId();
        investmentService.updatePrice(userId, request);
        log.info("Price updated for asset {} on {} by user {}", request.getAssetId(), request.getPriceDate(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @GetMapping("/portfolio")
    public ResponseEntity<PortfolioResponse> getPortfolio() {
        Long userId = extractUserId();
        PortfolioResponse portfolio = investmentService.getPortfolio(userId);
        log.debug("Portfolio retrieved for user {}: {} holdings", userId, portfolio.getHoldings().size());
        return ResponseEntity.ok(portfolio);
    }
}
