package com.example.helpdesk.kernel;

import java.util.Objects;
import java.util.Optional;

/**
 * A request for one page of a list. Lists use keyset pagination: {@code after}
 * is the cursor that the previous page returned, or empty for the first page.
 */
public record PageRequest(Optional<String> after, int size) {

    public static final int MAX_SIZE = 100;

    public PageRequest {
        Objects.requireNonNull(after, "after");
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidValue("page.size", "A page has between 1 and " + MAX_SIZE + " entries.");
        }
    }

    public static PageRequest first(int size) {
        return new PageRequest(Optional.empty(), size);
    }
}
