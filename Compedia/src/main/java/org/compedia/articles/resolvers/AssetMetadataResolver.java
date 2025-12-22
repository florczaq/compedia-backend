package org.compedia.articles.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.articles.services.AssetsService;
import org.compedia.exception.article.ArticleNotFoundException;
import org.compedia.exception.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class AssetMetadataResolver {
    private final AssetsService service;
    
    @MutationMapping
    public String uploadAssetMetadata (
      @Argument String id, @Argument String name, @Argument String articleId)
      throws MissingArgumentException, ArticleNotFoundException {
        service.uploadAssetMetadata(id, name, articleId);
        return id;
    }
    
}
