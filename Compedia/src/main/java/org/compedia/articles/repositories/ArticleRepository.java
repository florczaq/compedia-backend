package org.compedia.articles.repositories;

import org.compedia.articles.entities.Article;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ArticleRepository extends JpaRepository<Article, String> {
    boolean existsArticleById(String id);

    @EntityGraph(attributePaths = {"author", "references"}, type = EntityGraph.EntityGraphType.LOAD)
    Optional<Article> findWithAuthorAndReferencesById(String id);

    @Query("SELECT DISTINCT t FROM Article a JOIN a.tags t")
    List<String> findDistinctTags();

    @EntityGraph(attributePaths = {"author", "tags"})
    @Query("""
        SELECT DISTINCT a FROM Article a JOIN a.tags t
        WHERE t IN :tags
        ORDER BY a.datePosted DESC
        """)
    List<Article> findByAnyTag(@Param("tags") Collection<String> tags);

    @EntityGraph(attributePaths = {"author", "tags"})
    @Query(value = """
        SELECT DISTINCT a FROM Article a JOIN a.tags t
        WHERE LOWER(t) IN :tags
        ORDER BY a.datePosted DESC
        """,
        countQuery = """
        SELECT COUNT(DISTINCT a) FROM Article a JOIN a.tags t
        WHERE LOWER(t) IN :tags
        """)
    Page<Article> findByAnyTagIgnoreCase(@Param("tags") Collection<String> tags, Pageable pageable);

    @Query("""
        SELECT t, COUNT(a) FROM Article a JOIN a.tags t
        GROUP BY t ORDER BY COUNT(a) DESC, t
        """)
    List<Object[]> findTagUsage(Pageable pageable);

    @Query("""
        SELECT t, COUNT(a) FROM Article a JOIN a.tags t
        WHERE a.id <> :excludedArticleId
        GROUP BY t ORDER BY COUNT(a) DESC, t
        """)
    List<Object[]> findTagUsageExcluding(@Param("excludedArticleId") String excludedArticleId, Pageable pageable);

    @Override
    @EntityGraph(attributePaths = {"author", "tags"})
    List<Article> findAll();

    @Query("SELECT a FROM Article a")
    Page<Article> findAllArticles(Pageable pageable);

    /**
     * Case-insensitive substring search over title, content and tags, newest first.
     *
     * @param pattern a LIKE pattern in which '\\' is the escape character
     */
    @EntityGraph(attributePaths = {"author", "tags"})
    @Query("""
        SELECT DISTINCT a FROM Article a
        WHERE LOWER(a.title) LIKE :pattern ESCAPE '\\'
           OR LOWER(a.content) LIKE :pattern ESCAPE '\\'
           OR EXISTS (SELECT t FROM a.tags t WHERE LOWER(t) LIKE :pattern ESCAPE '\\')
        ORDER BY a.datePosted DESC
        """)
    List<Article> searchByText(@Param("pattern") String pattern);
}
