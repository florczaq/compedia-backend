package org.compedia.scienceArticles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.scienceArticles.dto.ScientificArticlesGraph;
import org.compedia.scienceArticles.entities.ScientificArticle;
import org.compedia.scienceArticles.services.ScienceArtService;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ScienceArtResolver {
    private final ScienceArtService scienceArtService;

    @QueryMapping
    public ScientificArticle scienceArticleMetadata(@Argument String doi) throws IllegalArgumentCustomException {
        return scienceArtService.getDOIMetadata(doi);
    }

    @QueryMapping
    public ScientificArticlesGraph scienceArticleGraph(@Argument String doi, @Argument int level) {
        return scienceArtService.getScientificArticlesGraph(doi, level);
    }
}
