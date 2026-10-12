package org.compedia.common.exceptions.handlers;

import graphql.ErrorClassification;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import lombok.NonNull;
import jakarta.validation.ConstraintViolationException;
import org.compedia.common.exceptions.custom.CustomException;
import org.compedia.scienceArticles.services.DoiLookupUnavailableException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.graphql.execution.DataFetcherExceptionResolver;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class ExceptionResolver implements DataFetcherExceptionResolver {
    @Override
    public @NonNull Mono<List<GraphQLError>> resolveException(
        @NonNull Throwable exception, @NonNull DataFetchingEnvironment environment) {

        if (exception instanceof CustomException customException) {
            return Mono.just(List.of(GraphqlErrorBuilder
                .newError()
                .errorType((customException).getErrorType())
                .message(customException.getMessage())
                .path(environment.getExecutionStepInfo().getPath())
                .location(environment.getField().getSourceLocation())
                .extensions(extensions(customException.getHttpStatusCode(), customException.getErrorCode()))
                .build()));
        }

        if (exception instanceof DoiLookupUnavailableException) {
            return Mono.just(List.of(GraphqlErrorBuilder
                .newError()
                .errorType(ServiceErrorType.SERVICE_UNAVAILABLE)
                .message(exception.getMessage())
                .path(environment.getExecutionStepInfo().getPath())
                .location(environment.getField().getSourceLocation())
                .extensions(extensions(503, "DOI_SERVICE_UNAVAILABLE"))
                .build()));
        }

        if (exception instanceof ConstraintViolationException) {
            return error(ErrorType.BAD_REQUEST, 400, exception.getMessage(), environment);
        }

        if (exception instanceof AuthenticationException || isAnonymousAccessDenied(exception)) {
            return error(ErrorType.UNAUTHORIZED, 401, "Authentication required", environment);
        }

        if (exception instanceof AccessDeniedException) {
            return error(ErrorType.FORBIDDEN, 403, "Access denied", environment);
        }

        if (exception instanceof DataIntegrityViolationException) {
            // The message contains SQL and constraint names; don't expose it
            return error(ErrorType.BAD_REQUEST, 400, "The request conflicts with existing data", environment);
        }

        // Default to HTTP 500 for internal errors
        return error(ErrorType.INTERNAL_ERROR, 500, exception.getMessage(), environment);
    }

    /** Error classifications that Spring's {@link ErrorType} doesn't have. */
    private enum ServiceErrorType implements ErrorClassification {
        SERVICE_UNAVAILABLE
    }

    private static Map<String, Object> extensions(int status, String code) {
        return code == null ? Map.of("statusCode", status) : Map.of("statusCode", status, "code", code);
    }

    private static boolean isAnonymousAccessDenied(Throwable exception) {
        if (!(exception instanceof AccessDeniedException)) return false;
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null || authentication instanceof AnonymousAuthenticationToken;
    }

    private static Mono<List<GraphQLError>> error(
        ErrorType type, int status, String message, DataFetchingEnvironment environment) {
        return Mono.just(List.of(GraphqlErrorBuilder
            .newError()
            .errorType(type)
            .message(message)
            .path(environment.getExecutionStepInfo().getPath())
            .location(environment.getField().getSourceLocation())
            .extensions(Map.of("statusCode", status))
            .build()));
    }
}
