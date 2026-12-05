package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Objects;

public record CommentText(String value) {

    public CommentText {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.isEmpty() || value.length() > Description.MAX_LENGTH) {
            throw new InvalidValue("text.length",
                    "A comment must have between 1 and 20,000 characters.");
        }
    }
}
