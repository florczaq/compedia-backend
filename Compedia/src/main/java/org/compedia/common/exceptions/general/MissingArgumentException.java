package org.compedia.common.exceptions.general;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class MissingArgumentException extends CustomException {
    public MissingArgumentException (
      String message, ErrorType errorType, int httpStatusCode) {
        super(message, errorType, httpStatusCode);
    }
    
    
    public MissingArgumentException (String message) {
        super(message, ErrorType.BAD_REQUEST, 422);
    }
}
