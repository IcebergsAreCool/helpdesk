package com.example.helpdesk.platform.rest;

import com.example.helpdesk.kernel.Violation;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.ElementKind;
import jakarta.validation.Path;
import jakarta.validation.ValidationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.StreamSupport;

/**
 * Replaces Quarkus's default response for Bean Validation errors with the
 * same Problem Details structure as the core's violations, with status 400.
 */
@Provider
public class MalformedRequests implements ExceptionMapper<ValidationException> {

    @Override
    public Response toResponse(ValidationException exception) {
        if (!(exception instanceof ConstraintViolationException e)) {
            return Problems.internalError();
        }
        if (e.getConstraintViolations().stream().anyMatch(MalformedRequests::onReturnValue)) {
            return Problems.internalError();   // our response is wrong, not the request
        }
        var violations = e.getConstraintViolations().stream()
                .map(MalformedRequests::toViolation)
                .sorted(Comparator.comparing(Violation::field))
                .toList();
        return Problems.malformed(violations);
    }

    private static Violation toViolation(ConstraintViolation<?> violation) {
        var field = field(violation.getPropertyPath());
        var constraint = violation.getConstraintDescriptor().getAnnotation().annotationType().getSimpleName();
        return new Violation(field, field + "." + constraint.toLowerCase(Locale.ROOT), violation.getMessage());
    }

    /** The last named node, such as {@code title} for {@code create.request.title}. */
    private static String field(Path path) {
        return StreamSupport.stream(path.spliterator(), false)
                .filter(node -> node.getKind() == ElementKind.PROPERTY || node.getKind() == ElementKind.PARAMETER)
                .reduce((_, last) -> last)
                .map(Path.Node::getName)
                .orElse("request");
    }

    private static boolean onReturnValue(ConstraintViolation<?> violation) {
        return StreamSupport.stream(violation.getPropertyPath().spliterator(), false)
                .anyMatch(node -> node.getKind() == ElementKind.RETURN_VALUE);
    }
}
