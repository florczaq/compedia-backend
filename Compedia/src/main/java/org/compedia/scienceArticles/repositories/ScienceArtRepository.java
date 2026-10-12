package org.compedia.scienceArticles.repositories;

import org.compedia.scienceArticles.entities.ScientificArticle;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface ScienceArtRepository extends JpaRepository<ScientificArticle, String> {
    /**
     * Loads the references together with the paper, so it can be used outside a session.
     * LOAD (not the default FETCH) keeps attributes the graph doesn't list at their mapped fetch type, so the EAGER
     * {@code authors} are still loaded. Listing both would fetch two bags at once, which Hibernate rejects.
     */
    @EntityGraph(attributePaths = "references", type = EntityGraph.EntityGraphType.LOAD)
    Optional<ScientificArticle> findWithReferencesByDoi(String doi);
}
