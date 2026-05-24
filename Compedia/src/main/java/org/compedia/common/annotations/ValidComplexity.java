package org.compedia.common.annotations;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import org.compedia.common.annotations.validators.ComplexityValidator;

import java.lang.annotation.*;

@Constraint(validatedBy = ComplexityValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Documented
public @interface ValidComplexity {
    String message () default "Invalid complexity value";
    Class<?>[] groups () default {};
    Class<? extends Payload>[] payload () default {};
    
    boolean allowNull () default false;
    boolean allowBlank () default false;
}
