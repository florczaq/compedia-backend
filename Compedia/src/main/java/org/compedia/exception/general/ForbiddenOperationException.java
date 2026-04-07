package org.compedia.exception.general;

import org.compedia.exception.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class ForbiddenOperationException extends CustomException {
    public ForbiddenOperationException (String message) {
        super(message, ErrorType.FORBIDDEN, 403);
    }
}

