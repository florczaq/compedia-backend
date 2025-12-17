package org.compedia.exception.article;

import org.compedia.exception.CustomException;
import org.springframework.graphql.execution.ErrorType;

public class ArticleNotFoundException extends CustomException {
    
    public ArticleNotFoundException (String message) {
        super(message, ErrorType.NOT_FOUND, 404);
    }
    
    public ArticleNotFoundException (String message, ErrorType errorType, int httpStatusCode) {
        super(message, errorType, httpStatusCode);
    }
}
