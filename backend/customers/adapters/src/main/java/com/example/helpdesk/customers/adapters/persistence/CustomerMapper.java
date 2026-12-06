package com.example.helpdesk.customers.adapters.persistence;

import com.example.helpdesk.customers.domain.Contact;
import com.example.helpdesk.customers.domain.Contract;
import com.example.helpdesk.customers.domain.ContractLevel;
import com.example.helpdesk.customers.domain.Customer;
import com.example.helpdesk.customers.domain.EmailAddress;
import com.example.helpdesk.customers.domain.Priority;
import com.example.helpdesk.customers.domain.SupportHours;
import com.example.helpdesk.customers.domain.Targets;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UserId;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Customers are mostly data, so the entity and the domain model are close, and the mapper is short. */
final class CustomerMapper {

    private CustomerMapper() {}

    static void copy(Customer customer, CustomerEntity entity) {
        entity.id = customer.id().value();
        entity.name = customer.name();
        var contract = customer.contract();
        var hours = contract.hours();
        entity.level = contract.level().name();
        entity.zone = hours.zone().getId();
        entity.opens = hours.opens();
        entity.closes = hours.closes();
        entity.workingDays = hours.workingDays().stream().sorted().map(DayOfWeek::name).collect(Collectors.toCollection(ArrayList::new));
        entity.holidays = hours.holidays().stream().sorted().collect(Collectors.toCollection(ArrayList::new));
        entity.targets = new TreeMap<>();
        contract.targets().forEach((priority, targets) -> entity.targets.put(priority.name(),
                Map.of("response", targets.response().toString(), "resolution", targets.resolution().toString())));

        var contacts = customer.contacts();
        var stored = new LinkedHashMap<String, ContactEntity>();
        entity.contacts.forEach(row -> stored.put(row.userId, row));
        entity.contacts.removeIf(row -> contacts.stream().noneMatch(c -> c.user().value().equals(row.userId)));
        for (var position = 0; position < contacts.size(); position++) {
            var contact = contacts.get(position);
            var row = stored.get(contact.user().value());
            if (row == null) {
                row = new ContactEntity();
                row.userId = contact.user().value();
                row.customer = entity;
                entity.contacts.add(row);
            }
            row.position = position;
            row.name = contact.name();
            row.email = contact.email().value();
        }
    }

    static Customer toDomain(CustomerEntity entity) {
        var targets = new LinkedHashMap<Priority, Targets>();
        entity.targets.forEach((priority, values) -> targets.put(Priority.valueOf(priority),
                new Targets(Duration.parse(values.get("response")), Duration.parse(values.get("resolution")))));
        var hours = new SupportHours(ZoneId.of(entity.zone), entity.opens, entity.closes,
                entity.workingDays.stream().map(DayOfWeek::valueOf).collect(Collectors.toSet()),
                new HashSet<>(entity.holidays));
        var contract = new Contract(ContractLevel.valueOf(entity.level), hours, targets);
        var contacts = entity.contacts.stream()
                .map(row -> new Contact(new UserId(row.userId), row.name, new EmailAddress(row.email)))
                .toList();
        return Customer.restore(new CustomerId(entity.id), entity.name, contract, contacts, entity.version);
    }
}
