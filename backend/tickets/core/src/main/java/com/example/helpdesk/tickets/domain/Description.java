package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Objects;

public record Description(String value) {

    public static final int MAX_LENGTH = 20_000;

    public Description {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.isEmpty() || value.length() > MAX_LENGTH) {
            throw new InvalidValue("description.length",
                    "The description must have between 1 and 20,000 characters.");
        }
    }
}
