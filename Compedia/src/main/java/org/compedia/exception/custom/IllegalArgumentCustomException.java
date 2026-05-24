package org.compedia.exception.custom;

import org.springframework.graphql.execution.ErrorType;

public class IllegalArgumentCustomException extends CustomException {
    
    public IllegalArgumentCustomException (String message) {
        super(message, ErrorType.BAD_REQUEST, 400);
    }
}
