package com.selvora.domain.investment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    Optional<PriceHistory> findTopByAssetIdOrderByPriceDateDesc(Long assetId);
    boolean existsByAssetIdAndPriceDate(Long assetId, LocalDate priceDate);
}
