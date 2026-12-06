package com.example.helpdesk.customers.adapters.rest;

import com.example.helpdesk.customers.domain.Customer;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** A customer for the contract administrators' pages, with contacts: personal data, for this role only. */
public record CustomerDetails(String id, String name, Contract contract, List<Contact> contacts) {

    public record Contract(String level, String zone, String opens, String closes, List<String> workingDays,
                           List<String> holidays, Map<String, Targets> targets) {}

    public record Targets(String response, String resolution) {}

    public record Contact(String user, String name, String email) {}

    static CustomerDetails from(Customer customer) {
        var contract = customer.contract();
        var hours = contract.hours();
        var targets = new TreeMap<String, Targets>();
        contract.targets().forEach((priority, t) ->
                targets.put(priority.name(), new Targets(t.response().toString(), t.resolution().toString())));
        return new CustomerDetails(customer.id().value(), customer.name(),
                new Contract(contract.level().name(), hours.zone().getId(), hours.opens().toString(),
                        hours.closes().toString(), hours.workingDays().stream().sorted().map(DayOfWeek::name).toList(),
                        hours.holidays().stream().sorted().map(LocalDate::toString).toList(), targets),
                customer.contacts().stream()
                        .map(c -> new Contact(c.user().value(), c.name(), c.email().value()))
                        .toList());
    }
}
