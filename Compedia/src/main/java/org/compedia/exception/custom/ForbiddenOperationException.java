package org.compedia.exception.custom;

import org.springframework.graphql.execution.ErrorType;

public class ForbiddenOperationException extends CustomException {
    public ForbiddenOperationException (String message) {
        super(message, ErrorType.FORBIDDEN, 403);
    }
}

