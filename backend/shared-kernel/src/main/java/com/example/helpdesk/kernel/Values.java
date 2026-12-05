package com.example.helpdesk.kernel;

import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Creates values from input, and collects what is wrong with the input instead
 * of stopping at the first problem.
 */
public final class Values {

    private Values() {}

    /**
     * Turns the input of one field into a value. A missing input, or a value
     * that throws {@link InvalidValue}, adds a violation for the field and
     * returns an empty optional.
     */
    public static <T> Optional<T> parse(String field, String input, Function<String, T> parser,
                                        List<Violation> violations) {
        if (input == null || input.isBlank()) {
            violations.add(new Violation(field, field + ".missing", "The " + field + " is missing."));
            return Optional.empty();
        }
        try {
            return Optional.of(parser.apply(input));
        } catch (InvalidValue invalid) {
            violations.add(new Violation(field, invalid.code(), invalid.getMessage()));
            return Optional.empty();
        }
    }
}
