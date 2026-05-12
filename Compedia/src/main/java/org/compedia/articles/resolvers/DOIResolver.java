package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.dto.DOIMetadata;
import org.compedia.articles.services.DOIService;
import org.compedia.exception.article.IllegalArgumentCustomException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class DOIResolver {
    private final DOIService doiService;

    @QueryMapping
    public DOIMetadata doiMetadata(@Argument String doi) throws IllegalArgumentCustomException {
        return doiService.getDOIMetadata(doi);
    }
}
