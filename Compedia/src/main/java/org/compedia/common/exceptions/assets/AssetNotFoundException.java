package org.compedia.common.exceptions.assets;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class AssetNotFoundException extends CustomException {
    
    public AssetNotFoundException (String assetId) {
        super("Asset with id: [" + assetId + "] not found", ErrorType.NOT_FOUND, 404);
    }
}
