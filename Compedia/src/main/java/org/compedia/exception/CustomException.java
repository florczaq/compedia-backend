package org.compedia.exception;


import lombok.Getter;
import org.springframework.graphql.execution.ErrorType;

@Getter
public abstract class CustomException extends Exception {
    protected ErrorType errorType = ErrorType.BAD_REQUEST;
    protected int httpStatusCode = 400;
    
    protected CustomException (String message) {
        super(message);
    }
    
    protected CustomException (String message, ErrorType errorType, int httpStatusCode) {
        super(message);
        this.errorType = errorType;
        this.httpStatusCode = httpStatusCode;
    }
    
    @SuppressWarnings("unused")
    protected CustomException (ErrorType errorType, int httpStatusCode) {
        super("Exception thrown with error type: " + errorType);
        this.errorType = errorType;
        this.httpStatusCode = httpStatusCode;
    }
    
}
