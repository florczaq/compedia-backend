package org.compedia.articles.repositories;

import org.compedia.articles.entities.AssetMetadata;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleAssetRepository extends JpaRepository<AssetMetadata, String> {

}
