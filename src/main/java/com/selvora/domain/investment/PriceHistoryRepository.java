package com.selvora.domain.investment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceHistoryRepository extends JpaRepository<PriceHistory, Long> {
    Optional<PriceHistory> findTopByAssetIdOrderByPriceDateDesc(Long assetId);
    boolean existsByAssetIdAndPriceDate(Long assetId, LocalDate priceDate);

    // Batched latest-price lookup for multiple assets in one query, instead of one
    // findTopByAssetIdOrderByPriceDateDesc call per asset.
    @Query("SELECT ph FROM PriceHistory ph WHERE ph.asset.id IN :assetIds AND ph.priceDate = " +
            "(SELECT MAX(ph2.priceDate) FROM PriceHistory ph2 WHERE ph2.asset.id = ph.asset.id)")
    List<PriceHistory> findLatestPricesForAssets(@Param("assetIds") List<Long> assetIds);
}
