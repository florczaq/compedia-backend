package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class ForbiddenOperationException extends CustomException {
    public ForbiddenOperationException (String message) {
        super(message, ErrorType.FORBIDDEN, 403);
    }
}

