package org.compedia.scienceArticles.repositories;

import org.compedia.scienceArticles.entities.ScientificArticle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ScienceArtRepository extends JpaRepository<ScientificArticle, String> {
}
