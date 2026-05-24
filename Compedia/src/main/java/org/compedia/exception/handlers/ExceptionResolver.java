package org.compedia.exception.handlers;

import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.schema.DataFetchingEnvironment;
import lombok.NonNull;
import org.compedia.exception.custom.CustomException;
import org.springframework.graphql.execution.DataFetcherExceptionResolver;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;

@Component
public class ExceptionResolver implements DataFetcherExceptionResolver {
    @Override
    public @NonNull Mono<List<GraphQLError>> resolveException (
      @NonNull Throwable exception, @NonNull DataFetchingEnvironment environment) {
        
        if (exception instanceof CustomException) {
            return Mono.just(List.of(GraphqlErrorBuilder
              .newError()
              .errorType(((CustomException) exception).getErrorType())
              .message(exception.getMessage())
              .path(environment.getExecutionStepInfo().getPath())
              .location(environment.getField().getSourceLocation())
              .extensions(Map.of("statusCode", ((CustomException) exception).getHttpStatusCode()))
              .build()));
        }
        
        return Mono.just(List.of(GraphqlErrorBuilder
          .newError()
          .errorType(ErrorType.INTERNAL_ERROR)
          .message(exception.getMessage())
          .path(environment.getExecutionStepInfo().getPath())
          .location(environment.getField().getSourceLocation())
          .extensions(Map.of("statusCode", 500)) // Default to HTTP 500 for internal errors
          .build()));
    }
}
