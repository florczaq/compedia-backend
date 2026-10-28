package org.compedia.scienceArticles.repositories;

import org.compedia.scienceArticles.entities.ScientificArticle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScienceArtRepository extends JpaRepository<ScientificArticle, String> {
    @EntityGraph(attributePaths = "references", type = EntityGraph.EntityGraphType.LOAD)
    Optional<ScientificArticle> findWithReferencesByDoi(String doi);
}
