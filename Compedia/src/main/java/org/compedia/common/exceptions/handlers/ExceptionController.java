package org.compedia.common.exceptions.handlers;

import jakarta.servlet.http.HttpServletRequest;
import org.compedia.common.exceptions.assets.AssetNotFoundException;
import org.compedia.common.exceptions.custom.CustomException;
import org.compedia.security.authentication.exceptions.AuthenticationFailedException;
import org.compedia.security.authentication.exceptions.UserAlreadyExistsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;

@RestControllerAdvice
public class ExceptionController {

    @ExceptionHandler(CustomException.class)
    public ResponseEntity<Map<String, Object>> handleCustomException(
        CustomException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), ex.getHttpStatusCode(), request);
    }

    @ExceptionHandler(AuthenticationFailedException.class)
    public ResponseEntity<Map<String, Object>> handleAuthenticationFailed(
        AuthenticationFailedException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.UNAUTHORIZED.value(), request);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<Map<String, Object>> handleUserAlreadyExists(
        UserAlreadyExistsException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.CONFLICT.value(), request);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgumentException(
        IllegalArgumentException ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.BAD_REQUEST.value(), request);
    }

    @ExceptionHandler(AssetNotFoundException.class)
    public ResponseEntity<Map<String, Object>> assetNotFoundHandler(AssetNotFoundException ex,
                                                                    HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), ex.getHttpStatusCode(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleException(
        Exception ex,
        HttpServletRequest request
    ) {
        return buildErrorResponse(ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR.value(), request);
    }

    private ResponseEntity<Map<String, Object>> buildErrorResponse(
        String message,
        int statusCode,
        HttpServletRequest request
    ) {
        Map<String, Object> body = new HashMap<>();
        body.put("status", statusCode);
        body.put("error", message);
        body.put("path", request.getRequestURI());

        return ResponseEntity.status(statusCode).body(body);
    }

}
