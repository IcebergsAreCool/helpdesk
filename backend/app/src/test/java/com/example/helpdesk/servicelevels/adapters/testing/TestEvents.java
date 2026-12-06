package com.example.helpdesk.servicelevels.adapters.testing;

import java.util.UUID;

/** Ticket events as the Tickets module publishes them, written by hand as a consumer test should. */
public final class TestEvents {

    private TestEvents() {}

    public static String ticketCreated(String ticketId, String customer, String occurredAt) {
        return """
                {"eventId":"%s","type":"TicketCreated","version":1,"occurredAt":"%s",\
                "ticketId":"%s","number":"HD-990001","customerId":"%s","category":"NETWORK","priority":"HIGH"}"""
                .formatted(UUID.randomUUID(), occurredAt, ticketId, customer);
    }
}
