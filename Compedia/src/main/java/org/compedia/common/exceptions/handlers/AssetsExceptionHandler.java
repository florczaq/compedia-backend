package org.compedia.common.exceptions.handlers;

import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(basePackages = "org.compedia.content.controllers")
public class AssetsExceptionHandler {
    
    
    
    @ExceptionHandler(Exception.class)
    public Map<String, String> generalExceptionHandler (Exception ex) {
        return Map.of("error", ex.getMessage(), "status", "500");
    }
}
