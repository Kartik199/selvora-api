package com.selvora.domain.investment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InvestmentLotRepository extends JpaRepository<InvestmentLot, Long> {
    List<InvestmentLot> findByOwnerIdOrderByAcquisitionDateAsc(Long ownerId);
    List<InvestmentLot> findByOwnerIdAndAssetIdOrderByAcquisitionDateAsc(Long ownerId, Long assetId);
}
