package org.compedia.exception.custom;

import org.springframework.graphql.execution.ErrorType;

public class TokenLimitExceededException extends CustomException {
    
    public TokenLimitExceededException () {
        super("Token limit exceeded. Please try again later.", ErrorType.BAD_REQUEST, 429);
    }
}
