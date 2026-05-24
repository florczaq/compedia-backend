package org.compedia.common.exceptions.article;

import org.compedia.common.exceptions.custom.CustomException;
import org.springframework.graphql.execution.ErrorType;

@SuppressWarnings("unused")
public class WrongArticleIdFormat extends CustomException {
    public WrongArticleIdFormat (String message, ErrorType errorType, int httpStatusCode) {
        super(message, errorType, httpStatusCode);
    }
    
    public WrongArticleIdFormat (String message) {
        super(message);
    }
}
