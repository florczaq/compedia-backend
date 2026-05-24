package org.compedia.global.rateLimiter;

import graphql.language.Document;
import graphql.language.OperationDefinition;
import graphql.parser.Parser;
import graphql.parser.InvalidSyntaxException;
import io.github.bucket4j.Bucket;
import lombok.NonNull;
import org.compedia.common.exceptions.article.IllegalArgumentCustomException;
import org.compedia.common.exceptions.general.TokenLimitExceededException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.graphql.server.WebGraphQlInterceptor;
import org.springframework.graphql.server.WebGraphQlRequest;
import org.springframework.graphql.server.WebGraphQlResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

import java.time.Duration;
import java.util.List;

@Component
public class RateLimiterGraphQL implements WebGraphQlInterceptor {
    
    private final Bucket queryBucket;
    private final Bucket mutationBucket;
    private final Parser parser = new Parser();
    
    public RateLimiterGraphQL (@Value("${ratelimiter.graphql.queries.limit:100}") int queryLimit,
      @Value("${ratelimiter.graphql.mutations.limit:50}") int mutationLimit,
      @Value("${ratelimiter.timewindow:60000}") int timeWindowMs
    ) {
        this.queryBucket = Bucket
          .builder()
          .addLimit(limit -> limit.capacity(queryLimit).refillGreedy(queryLimit, Duration.ofMillis(timeWindowMs)))
          .build();
        
        this.mutationBucket = Bucket
          .builder()
          .addLimit(
            limit -> limit.capacity(mutationLimit).refillGreedy(mutationLimit, Duration.ofMillis(timeWindowMs)))
          .build();
    }
    
    @Override
    public @NonNull Mono<WebGraphQlResponse> intercept (@NonNull WebGraphQlRequest request,
      @NonNull Chain chain
    ) {
        boolean isMutation;
        
        try {
            isMutation = isMutationRequest(request);
        } catch (InvalidSyntaxException e) {
            return Mono.error(new IllegalArgumentCustomException("Invalid GraphQL syntax"));
        } catch (IllegalArgumentCustomException e) {
            return Mono.error(e);
        }
        
        Bucket bucket = isMutation ? mutationBucket : queryBucket;
        if (bucket.tryConsume(1)) {
            return chain.next(request);
        }
        return Mono.error(new TokenLimitExceededException());
    }
    
    private boolean isMutationRequest (WebGraphQlRequest request) throws IllegalArgumentCustomException {
        Document document = parser.parseDocument(request.getDocument());
        List<OperationDefinition> operations = document
          .getDefinitions()
          .stream()
          .filter(OperationDefinition.class::isInstance)
          .map(OperationDefinition.class::cast)
          .toList();
        
        if (operations.isEmpty()) {
            throw new IllegalArgumentCustomException("No operations found in the GraphQL request");
        }
        
        if (operations.size() > 1) {
            throw new IllegalArgumentCustomException("Multiple operations in a single request are not supported");
        }
        
        OperationDefinition operation = operations.getFirst();
        
        return operation.getOperation() == OperationDefinition.Operation.MUTATION;
    }
    
}