package com.example.helpdesk.customers.adapters.messaging;

import java.util.List;
import java.util.Map;

/** The message formats of the topic {@code helpdesk.customers}, version 1. */
final class CustomerMessages {

    private CustomerMessages() {}

    /**
     * A customer's contract as the other modules need it: the level for the
     * Tickets module, the support hours and targets for the Service levels
     * module. Times are local to the zone; durations are ISO-8601.
     */
    record ContractChangedV1(String customerId, String level, SupportHoursV1 supportHours,
                             Map<String, TargetsV1> targets) {}

    record SupportHoursV1(String zone, String opens, String closes, List<String> workingDays, List<String> holidays) {}

    record TargetsV1(String response, String resolution) {}

    /** Only IDs: the event itself must not spread the personal data it asks to erase. */
    record ContactErasedV1(String customerId, String contactId) {}
}
