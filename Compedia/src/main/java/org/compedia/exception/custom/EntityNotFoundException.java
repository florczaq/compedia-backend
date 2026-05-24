package org.compedia.exception.custom;

import org.springframework.graphql.execution.ErrorType;

public class EntityNotFoundException extends CustomException {

    public EntityNotFoundException (
      String message
    ) {
        super(message, ErrorType.NOT_FOUND, 404);
    }
}
