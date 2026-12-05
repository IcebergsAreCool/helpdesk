package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Objects;
import java.util.regex.Pattern;

/** The number by which people know a ticket: HD- followed by six digits. */
public record TicketNumber(String value) {

    private static final Pattern FORMAT = Pattern.compile("HD-\\d{6}");

    public TicketNumber {
        Objects.requireNonNull(value, "value");
        if (!FORMAT.matcher(value).matches()) {
            throw new InvalidValue("ticket-number.format", "Not a ticket number: " + value);
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
