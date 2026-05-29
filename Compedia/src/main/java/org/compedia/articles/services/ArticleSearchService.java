package org.compedia.articles.services;

import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import lombok.RequiredArgsConstructor;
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
public class ArticleSearchService {
    private final ElasticsearchOperations elasticsearchOperations;
    private final ArticleRepository articleRepository;

    @EventListener(ApplicationReadyEvent.class)
    public void syncOnStartup() {
        elasticsearchOperations.save(articleRepository.findAll());
    }

    public List<Article> searchByText(String text) {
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
    }

    public void index(Article article) {
        elasticsearchOperations.save(article);
    }

    public void remove(String id) {
        elasticsearchOperations.delete(id, Article.class);
    }
}