package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

public class PayloadTooLargeException extends CustomException {
    public PayloadTooLargeException(String message) {
        super(message, ErrorType.BAD_REQUEST, 413);
    }
}
