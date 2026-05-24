package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class AssetNotFoundException extends CustomException {
    
    public AssetNotFoundException (String assetId) {
        super("Asset with id: [" + assetId + "] not found", ErrorType.NOT_FOUND, 404);
    }
}
