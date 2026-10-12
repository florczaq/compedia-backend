package org.compedia.assets.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class AssetMetadataResolver {
    private final AssetsService service;
    
    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public String uploadAssetMetadata (
      @Argument String id, @Argument String name, @Argument String articleId, Authentication authentication)
      throws MissingArgumentException, ForbiddenOperationException {
        service.uploadAssetMetadata(id, name, articleId, authentication.getName());
        return id;
    }
    
}
