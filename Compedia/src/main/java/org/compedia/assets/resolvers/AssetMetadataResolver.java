package org.compedia.assets.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.general.MissingArgumentException;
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
      throws MissingArgumentException {
        service.uploadAssetMetadata(id, name, articleId);
        return id;
    }
    
}
