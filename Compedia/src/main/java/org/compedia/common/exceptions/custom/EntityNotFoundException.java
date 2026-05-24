package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class EntityNotFoundException extends CustomException {

    public EntityNotFoundException (
      String message
    ) {
        super(message, ErrorType.NOT_FOUND, 404);
    }
}
