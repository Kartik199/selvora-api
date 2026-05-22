package com.selvora.domain.investment;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssetRepository extends JpaRepository<Asset, Long> {
    List<Asset> findByOwnerId(Long ownerId);
    Optional<Asset> findByOwnerIdAndId(Long ownerId, Long id);
    List<Asset> findByTypeAndMfSchemeCodeIsNotNull(Asset.AssetType type);
    boolean existsByOwnerIdAndNameAndType(Long ownerId, String name, Asset.AssetType type);

    List<Asset> findByTypeInAndSymbolIsNotNull(List<Asset.AssetType> types);
}
