package com.example.helpdesk.kernel;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** One page of a list, with the cursor for the next page if there is one. */
public record Page<T>(List<T> items, Optional<String> next) {

    public Page {
        items = List.copyOf(items);
        Objects.requireNonNull(next, "next");
    }

    public static <T> Page<T> empty() {
        return new Page<>(List.of(), Optional.empty());
    }
}
