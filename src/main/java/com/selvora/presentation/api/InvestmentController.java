package com.selvora.presentation.api;

import com.selvora.application.investment.InvestmentService;
import com.selvora.infrastructure.security.CurrentUserId;
import com.selvora.presentation.dto.investment.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/investments")
@Slf4j
@RequiredArgsConstructor
@Tag(name = "Investments", description = "Assets, lots (BUY/SELL), price history, and portfolio")
public class InvestmentController {

    private final InvestmentService investmentService;

    @Operation(summary = "Create asset", description = "Registers a new investment asset (mutual fund, equity, ETF, gold, etc.) to track lots and prices against.")
    @PostMapping("/assets")
    public ResponseEntity<AssetResponse> createAsset(@CurrentUserId Long userId, @Valid @RequestBody CreateAssetRequest request) {
        AssetResponse asset = investmentService.createAsset(userId, request);
        log.info("Created asset {} for user {}", asset.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(asset);
    }

    @Operation(summary = "List assets")
    @GetMapping("/assets")
    public ResponseEntity<List<AssetResponse>> getAssets(@CurrentUserId Long userId) {
        return ResponseEntity.ok(investmentService.getAssets(userId));
    }

    @Operation(summary = "Get asset")
    @GetMapping("/assets/{assetId}")
    public ResponseEntity<AssetResponse> getAsset(@CurrentUserId Long userId, @PathVariable Long assetId) {
        return ResponseEntity.ok(investmentService.getAsset(userId, assetId));
    }

    @Operation(summary = "Record a lot", description = "Records a BUY or SELL of an asset. For SELL, costPerUnit is computed server-side from the weighted-average cost of existing holdings and any client-submitted value is ignored.")
    @PostMapping("/lots")
    public ResponseEntity<LotResponse> recordLot(@CurrentUserId Long userId, @Valid @RequestBody RecordLotRequest request) {
        LotResponse lot = investmentService.recordLot(userId, request);
        log.info("Recorded lot {} for user {}", lot.getId(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(lot);
    }

    @Operation(summary = "List lots", description = "Returns all lots, optionally filtered to a single asset.")
    @GetMapping("/lots")
    public ResponseEntity<List<LotResponse>> getLots(
            @CurrentUserId Long userId,
            @RequestParam(required = false) Long assetId) {
        return ResponseEntity.ok(investmentService.getLots(userId, assetId));
    }

    @Operation(summary = "Record a price", description = "Manually records the price of an asset on a given date. Fails if a price already exists for that asset/date.")
    @PostMapping("/prices")
    public ResponseEntity<Void> updatePrice(@CurrentUserId Long userId, @Valid @RequestBody UpdatePriceRequest request) {
        investmentService.updatePrice(userId, request);
        log.info("Price updated for asset {} on {} by user {}", request.getAssetId(), request.getPriceDate(), userId);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @Operation(summary = "Get portfolio", description = "Returns holdings with current value, gain/loss, and totals, derived from net lot positions and the latest recorded price per asset.")
    @GetMapping("/portfolio")
    public ResponseEntity<PortfolioResponse> getPortfolio(@CurrentUserId Long userId) {
        PortfolioResponse portfolio = investmentService.getPortfolio(userId);
        log.debug("Portfolio retrieved for user {}: {} holdings", userId, portfolio.getHoldings().size());
        return ResponseEntity.ok(portfolio);
    }
}
