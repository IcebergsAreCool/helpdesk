package com.example.helpdesk.servicelevels.adapters.persistence;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.servicelevels.application.ContractTermsCopies;
import com.example.helpdesk.servicelevels.domain.BusinessHours;
import com.example.helpdesk.servicelevels.domain.ContractTerms;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.example.helpdesk.servicelevels.domain.Targets;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.stream.Collectors;

@ApplicationScoped
class JpaContractTermsCopies implements ContractTermsCopies {

    @Override
    public Optional<ContractTerms> termsOf(CustomerId customer) {
        return ContractTermsEntity.<ContractTermsEntity>findByIdOptional(customer.value()).map(e -> {
            var targets = new TreeMap<Priority, Targets>();
            e.targets.forEach((priority, t) -> targets.put(Priority.valueOf(priority),
                    new Targets(Duration.parse(t.get("response")), Duration.parse(t.get("resolution")))));
            var calendar = new BusinessHours(ZoneId.of(e.zone), e.opens, e.closes,
                    e.workingDays.stream().map(DayOfWeek::valueOf).collect(Collectors.toSet()),
                    new HashSet<>(e.holidays));
            return new ContractTerms(customer, calendar, targets, e.changedAt);
        });
    }

    /** Stores the terms, unless the copy already holds newer ones: a late event never overwrites. */
    @Override
    public void record(ContractTerms terms) {
        ContractTermsEntity entity = ContractTermsEntity.findById(terms.customer().value());
        if (entity != null && !entity.changedAt.isBefore(terms.changedAt())) {
            return;
        }
        if (entity == null) {
            entity = new ContractTermsEntity();
            entity.customerId = terms.customer().value();
        }
        switch (terms.calendar()) {
            case BusinessHours hours -> {
                entity.zone = hours.zone().getId();
                entity.opens = hours.opens();
                entity.closes = hours.closes();
                entity.workingDays = hours.workingDays().stream().sorted().map(DayOfWeek::name)
                        .collect(Collectors.toCollection(ArrayList::new));
                entity.holidays = hours.holidays().stream().sorted().collect(Collectors.toCollection(ArrayList::new));
            }
        }
        var targets = new TreeMap<String, Map<String, String>>();
        terms.targets().forEach((priority, t) -> targets.put(priority.name(),
                Map.of("response", t.response().toString(), "resolution", t.resolution().toString())));
        entity.targets = targets;
        entity.changedAt = terms.changedAt();
        // Only now: Hibernate inserts the state the entity has when it is persisted.
        if (!entity.isPersistent()) {
            entity.persist();
        }
    }
}
