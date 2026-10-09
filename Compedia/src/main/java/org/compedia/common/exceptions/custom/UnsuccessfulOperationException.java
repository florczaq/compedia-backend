package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class UnsuccessfulOperationException extends CustomException {
    public UnsuccessfulOperationException(String message) {
        super(message, ErrorType.INTERNAL_ERROR, 500);
    }
}

