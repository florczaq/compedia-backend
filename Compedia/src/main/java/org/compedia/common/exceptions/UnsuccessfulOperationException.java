package org.compedia.common.exceptions;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class UnsuccessfulOperationException extends CustomException {
    public UnsuccessfulOperationException(String message) {
        super(message, ErrorType.INTERNAL_ERROR, 500);
    }

    public UnsuccessfulOperationException(String message, String errorCode) {
        super(message, ErrorType.INTERNAL_ERROR, 500, errorCode);
    }
}

