package org.compedia.common.exceptions.general;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class EntityNotFoundException extends CustomException
{

    public EntityNotFoundException (
      String message
    ) {
        super(message, ErrorType.NOT_FOUND, 404);
    }
}
