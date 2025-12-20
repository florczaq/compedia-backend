package org.compedia.articles.controllers.handler;

import org.compedia.exception.assets.AssetNotFoundException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(basePackages = "org.compedia.articles.controllers")
public class AssetsExceptionHandler {
    
    @ExceptionHandler(AssetNotFoundException.class)
    public Map<String, String> assetNotFoundHandler (AssetNotFoundException ex) {
        return Map.of("error", ex.getMessage(), "status", "404");
    }
}
