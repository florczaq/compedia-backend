package org.compedia.articles.services;

import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.compedia.articles.entities.Article;
import org.compedia.articles.repositories.ArticleRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArticleSearchService {
    private final ElasticsearchOperations elasticsearchOperations;
    private final ArticleRepository articleRepository;

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        try {
            elasticsearchOperations.save(articleRepository.findAll());
            log.info("Elasticsearch sync on startup completed");
        } catch (Exception e) {
            log.warn("Elasticsearch sync on startup failed (ES may be unavailable): {}", e.getMessage());
        }
    }

    public List<Article> searchByText(String text) {
        try {
            var query = NativeQuery.builder()
                .withQuery(q -> q.multiMatch(mm -> mm
                    .query(text)
                    .fields(List.of("title^2", "content", "tags"))
                    .type(TextQueryType.BestFields)
                    .fuzziness("AUTO")
                    .prefixLength(1)
                    .maxExpansions(50)
                ))
                .build();

            return elasticsearchOperations.search(query, Article.class)
                .stream()
                .map(SearchHit::getContent)
                .toList();
        } catch (Exception e) {
            log.warn("Elasticsearch search failed (ES may be unavailable): {}", e.getMessage());
            return List.of();
        }
    }

    public void index(Article article) {
        try {
            elasticsearchOperations.save(article);
        } catch (Exception e) {
            log.warn("Failed to index article {} in Elasticsearch: {}", article.getId(), e.getMessage());
        }
    }

    public void remove(String id) {
        try {
            elasticsearchOperations.delete(id, Article.class);
        } catch (Exception e) {
            log.warn("Failed to remove article {} from Elasticsearch: {}", id, e.getMessage());
        }
    }
}