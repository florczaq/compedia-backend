package org.compedia.exception.custom;

import org.springframework.graphql.execution.ErrorType;

public class WrongArticleIdFormat extends CustomException {
    public WrongArticleIdFormat (String message, ErrorType errorType, int httpStatusCode) {
        super(message, errorType, httpStatusCode);
    }
    
    public WrongArticleIdFormat (String message) {
        super(message);
    }
}
