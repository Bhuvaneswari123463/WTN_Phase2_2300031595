package com.learnsphere.content.repository;

import com.learnsphere.content.entity.MaterialAsset;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MaterialAssetRepository extends JpaRepository<MaterialAsset, String> {

    Optional<MaterialAsset> findByIdAndAssetScope(String id, String assetScope);
}
