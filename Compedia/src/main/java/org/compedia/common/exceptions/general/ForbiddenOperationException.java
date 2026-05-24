package org.compedia.common.exceptions.general;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class ForbiddenOperationException extends CustomException {
    public ForbiddenOperationException (String message) {
        super(message, ErrorType.FORBIDDEN, 403);
    }
}

