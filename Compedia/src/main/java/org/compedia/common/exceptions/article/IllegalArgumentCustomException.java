package org.compedia.common.exceptions.article;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class IllegalArgumentCustomException extends CustomException {
    
    public IllegalArgumentCustomException (String message) {
        super(message, ErrorType.BAD_REQUEST, 400);
    }

    public IllegalArgumentCustomException (String message, String errorCode) {
        super(message, ErrorType.BAD_REQUEST, 400, errorCode);
    }
}
