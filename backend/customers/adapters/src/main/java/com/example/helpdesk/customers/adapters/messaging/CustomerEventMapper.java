package com.example.helpdesk.customers.adapters.messaging;

import com.example.helpdesk.customers.adapters.messaging.CustomerMessages.ContactErasedV1;
import com.example.helpdesk.customers.adapters.messaging.CustomerMessages.ContractChangedV1;
import com.example.helpdesk.customers.adapters.messaging.CustomerMessages.SupportHoursV1;
import com.example.helpdesk.customers.adapters.messaging.CustomerMessages.TargetsV1;
import com.example.helpdesk.customers.domain.ContactErased;
import com.example.helpdesk.customers.domain.ContractChanged;
import com.example.helpdesk.customers.domain.CustomerEvent;
import com.example.helpdesk.platform.messaging.OutboxEntry;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.TreeMap;

public final class CustomerEventMapper {

    public static final String TOPIC = "helpdesk.customers";

    private final OutgoingEvents events;

    public CustomerEventMapper(OutgoingEvents events) {
        this.events = events;
    }

    public OutboxEntry toEntry(CustomerEvent event) {
        return switch (event) {
            case ContractChanged e -> {
                var hours = e.contract().hours();
                var targets = new TreeMap<String, TargetsV1>();
                e.contract().targets().forEach((priority, t) -> targets.put(priority.name(),
                        new TargetsV1(t.response().toString(), t.resolution().toString())));
                yield events.entry(TOPIC, e.customer().value(), "ContractChanged", 1, e.changedAt(),
                        new ContractChangedV1(e.customer().value(), e.contract().level().name(),
                                new SupportHoursV1(hours.zone().getId(), hours.opens().toString(),
                                        hours.closes().toString(),
                                        hours.workingDays().stream().sorted().map(DayOfWeek::name).toList(),
                                        hours.holidays().stream().sorted().map(LocalDate::toString).toList()),
                                targets));
            }
            // The contact's ID as key: the topic is compacted, and an erasure must not replace
            // the customer's latest contract, which a local copy rebuilds from (Chapter 16).
            case ContactErased e -> events.entry(TOPIC, e.contact().value(), "ContactErased", 1, e.erasedAt(),
                    new ContactErasedV1(e.customer().value(), e.contact().value()));
        };
    }
}
