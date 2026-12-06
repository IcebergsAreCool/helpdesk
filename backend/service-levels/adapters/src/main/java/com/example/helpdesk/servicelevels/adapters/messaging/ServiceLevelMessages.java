package com.example.helpdesk.servicelevels.adapters.messaging;

import java.util.UUID;

/** The message formats of the topic {@code helpdesk.service-levels}, version 1. */
final class ServiceLevelMessages {

    private ServiceLevelMessages() {}

    /** {@code deadline} is RESPONSE or RESOLUTION. */
    record DeadlineAtRiskV1(UUID ticketId, String deadline) {}

    record DeadlineMissedV1(UUID ticketId, String deadline) {}
}
