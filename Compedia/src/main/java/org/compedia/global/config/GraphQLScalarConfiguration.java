package org.compedia.global.config;

import graphql.GraphQLContext;
import graphql.execution.CoercedVariables;
import graphql.language.StringValue;
import graphql.language.Value;
import graphql.schema.Coercing;
import graphql.schema.CoercingParseLiteralException;
import graphql.schema.CoercingParseValueException;
import graphql.schema.CoercingSerializeException;
import graphql.schema.GraphQLScalarType;
import org.compedia.CompediaApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.RuntimeWiringConfigurer;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.Locale;

/**
 * `DateTime` scalar: ISO-8601 instant with an explicit zone (e.g. 2026-10-18T12:00:00Z).
 * LocalDateTime values are stored in the project time zone, so clients no longer have to guess it.
 */
@Configuration
public class GraphQLScalarConfiguration {
    private static final ZoneId ZONE = CompediaApplication.ZONE_ID;

    @Bean
    public RuntimeWiringConfigurer dateTimeScalarConfigurer() {
        return wiring -> wiring.scalar(DATE_TIME);
    }

    static final GraphQLScalarType DATE_TIME = GraphQLScalarType.newScalar()
        .name("DateTime")
        .description("ISO-8601 date-time with explicit zone, e.g. 2026-10-18T12:00:00Z")
        .coercing(new Coercing<LocalDateTime, String>() {
            @Override
            public String serialize(Object input, GraphQLContext context, Locale locale) {
                if (input instanceof LocalDateTime value) return value.atZone(ZONE).toInstant().toString();
                if (input instanceof Instant value) return value.toString();
                if (input instanceof String value) return parse(value, CoercingSerializeException::new).atZone(ZONE).toInstant().toString();
                throw new CoercingSerializeException("Cannot serialize " + input.getClass().getSimpleName() + " as DateTime");
            }

            @Override
            public LocalDateTime parseValue(Object input, GraphQLContext context, Locale locale) {
                if (input instanceof String value) return parse(value, CoercingParseValueException::new);
                throw new CoercingParseValueException("DateTime must be a string");
            }

            @Override
            public LocalDateTime parseLiteral(Value<?> input, CoercedVariables variables, GraphQLContext context, Locale locale) {
                if (input instanceof StringValue value) return parse(value.getValue(), CoercingParseLiteralException::new);
                throw new CoercingParseLiteralException("DateTime must be a string");
            }

            private <E extends RuntimeException> LocalDateTime parse(String value, java.util.function.Function<String, E> error) {
                try {
                    return value.endsWith("Z") || value.matches(".*[+-]\\d{2}:\\d{2}$")
                        ? LocalDateTime.ofInstant(java.time.OffsetDateTime.parse(value).toInstant(), ZONE)
                        : LocalDateTime.parse(value);
                } catch (DateTimeParseException e) {
                    throw error.apply("Invalid DateTime: " + value);
                }
            }
        })
        .build();
}
