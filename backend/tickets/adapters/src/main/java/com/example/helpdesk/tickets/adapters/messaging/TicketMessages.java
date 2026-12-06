package com.example.helpdesk.tickets.adapters.messaging;

import java.util.UUID;

/**
 * The message formats of the topic {@code helpdesk.tickets}, version 1. They
 * are the contract with the other modules, so they live here, in the adapter,
 * and do not change when the domain changes. The envelope (eventId, type,
 * version, occurredAt) is added when the event is written.
 */
final class TicketMessages {

    private TicketMessages() {}

    record TicketCreatedV1(UUID ticketId, String number, String customerId, String category, String priority) {}

    record FirstResponseGivenV1(UUID ticketId, String agentId) {}

    record TicketWaitingForCustomerV1(UUID ticketId) {}

    record CustomerRepliedV1(UUID ticketId) {}

    /** {@code moveToTeam} is null if the ticket stays with its team. */
    record TicketReclassifiedV1(UUID ticketId, String category, String priority, String moveToTeam) {}

    record TicketResolvedV1(UUID ticketId, String customerId, String teamId, String resolvedBy) {}

    record TicketReopenedV1(UUID ticketId, String reason) {}

    record TicketClosedV1(UUID ticketId) {}
}
