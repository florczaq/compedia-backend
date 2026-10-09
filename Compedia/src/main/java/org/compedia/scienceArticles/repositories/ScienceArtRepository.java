package org.compedia.scienceArticles.repositories;

import org.compedia.scienceArticles.entities.ScientificArticle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScienceArtRepository extends JpaRepository<ScientificArticle, String> {
    /** Loads the references together with the paper, so it can be used outside a session. */
    @EntityGraph(attributePaths = "references")
    Optional<ScientificArticle> findWithReferencesByDoi(String doi);
}
