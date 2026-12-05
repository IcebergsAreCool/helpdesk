package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Objects;

public record TicketTitle(String value) {

    public TicketTitle {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.length() < 5 || value.length() > 200) {
            throw new InvalidValue("title.length",
                    "The title must have between 5 and 200 characters.");
        }
    }
}
