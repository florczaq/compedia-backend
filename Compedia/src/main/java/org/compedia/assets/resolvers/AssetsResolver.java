package org.compedia.assets.resolvers;

import lombok.RequiredArgsConstructor;
import org.compedia.assets.entities.AssetMetadata;
import org.compedia.assets.services.AssetsService;
import org.compedia.common.exceptions.general.ForbiddenOperationException;
import org.compedia.common.exceptions.general.MissingArgumentException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class AssetsResolver {

    private final AssetsService assetsService;

    @MutationMapping
    @PreAuthorize("isAuthenticated()")
    public AssetMetadata editAssetMetadata(
        @Argument String id,
        @Argument String name,
        Authentication authentication
    ) throws MissingArgumentException, ForbiddenOperationException {
        return assetsService.renameAsset(id, name, authentication.getName());
    }

    @SchemaMapping(typeName = "AssetMetadata", field = "articleId")
    public String getArticleId(AssetMetadata asset) {
        return asset.getArticle().getId();
    }
}