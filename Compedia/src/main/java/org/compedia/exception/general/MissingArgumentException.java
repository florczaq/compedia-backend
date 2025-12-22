package org.compedia.exception.general;

import org.compedia.exception.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class MissingArgumentException extends CustomException {
    public MissingArgumentException (
      String message, ErrorType errorType, int httpStatusCode) {
        super(message, errorType, httpStatusCode);
    }
    
    
    public MissingArgumentException (String message) {
        super(message, ErrorType.BAD_REQUEST, 422);
    }
}
