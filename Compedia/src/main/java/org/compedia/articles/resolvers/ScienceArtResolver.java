package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.entities.ScientificArticle;
import org.compedia.articles.services.ScienceArtService;
import org.compedia.exception.article.IllegalArgumentCustomException;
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
}
