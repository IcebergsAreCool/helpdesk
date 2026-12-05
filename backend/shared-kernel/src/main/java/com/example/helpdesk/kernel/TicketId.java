package com.example.helpdesk.kernel;

import java.util.Objects;
import java.util.UUID;

/** The technical identity of a ticket. People use the ticket number instead. */
public record TicketId(UUID value) {

    public TicketId {
        Objects.requireNonNull(value, "value");
    }

    public static TicketId parse(String text) {
        try {
            return new TicketId(UUID.fromString(text));
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new InvalidValue("ticket-id.invalid", "Not a ticket ID: '" + text + "'.");
        }
    }

    @Override
    public String toString() {
        return value.toString();
    }
}
