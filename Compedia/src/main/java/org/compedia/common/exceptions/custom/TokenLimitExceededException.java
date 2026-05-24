package org.compedia.common.exceptions.custom;

import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class TokenLimitExceededException extends CustomException {
    
    public TokenLimitExceededException () {
        super("Token limit exceeded. Please try again later.", ErrorType.BAD_REQUEST, 429);
    }
}
