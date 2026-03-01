package org.compedia.exception.article;

import org.compedia.exception.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class IllegalArgumentCustomException extends CustomException {
    
    public IllegalArgumentCustomException (String message) {
        super(message, ErrorType.BAD_REQUEST, 400);
    }
}
