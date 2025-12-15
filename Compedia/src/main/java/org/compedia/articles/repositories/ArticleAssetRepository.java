package org.compedia.articles.repositories;

import org.compedia.articles.entities.ArticleAsset;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleAssetRepository extends JpaRepository<ArticleAsset, Integer> {
}
