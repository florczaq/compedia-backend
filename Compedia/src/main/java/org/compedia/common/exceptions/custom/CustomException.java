package org.compedia.common.exceptions.custom;


import lombok.Getter;
import org.springframework.graphql.execution.ErrorType;

/**
 * Base class for all custom exceptions in the application.
 * It includes an ErrorType for GraphQL error handling and an HTTP status code for REST responses.
 */
@Getter
public abstract class CustomException extends Exception {
    protected ErrorType errorType = ErrorType.BAD_REQUEST;
    protected int httpStatusCode = 400;
    /** Stable machine-readable code (e.g. {@code EMAIL_TAKEN}) sent in the GraphQL error extensions; may be null. */
    protected String errorCode;

    protected CustomException (String message) {
        super(message);
    }

    protected CustomException (String message, ErrorType errorType, int httpStatusCode) {
        super(message);
        this.errorType = errorType;
        this.httpStatusCode = httpStatusCode;
    }

    protected CustomException (String message, ErrorType errorType, int httpStatusCode, String errorCode) {
        this(message, errorType, httpStatusCode);
        this.errorCode = errorCode;
    }
    
    @SuppressWarnings("unused")
    protected CustomException (ErrorType errorType, int httpStatusCode) {
        super("Exception thrown with error type: " + errorType);
        this.errorType = errorType;
        this.httpStatusCode = httpStatusCode;
    }
    
}
