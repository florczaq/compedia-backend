package org.compedia.articles.repositories;

import org.compedia.articles.entities.ScientificArticle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ScienceArtRepository extends JpaRepository<ScientificArticle, String> {
}
