package org.compedia.assets.repositories;

import org.compedia.assets.entities.AssetMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleAssetRepository extends JpaRepository<AssetMetadata, String> {

}
