package com.example.helpdesk.customers.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.customers.domain.Customer;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** The data maintenance of the Customers module. Every method needs the permission contract:maintain. */
public interface MaintainCustomers {

    List<Customer> list(Actor actor);

    Optional<Customer> get(String id, Actor actor);

    Outcome register(String id, String name, ContractInput contract, Actor actor);

    Outcome changeContract(String id, ContractInput contract, Actor actor);

    Outcome addContact(String id, String user, String name, String email, Actor actor);

    Outcome eraseContact(String id, String user, Actor actor);

    /** A contract as the caller sent it. Times as 09:00, durations as PT4H, days as MONDAY. */
    record ContractInput(String level, String zone, String opens, String closes, Set<String> workingDays,
                         Set<String> holidays, Map<String, TargetsInput> targets) {}

    record TargetsInput(String response, String resolution) {}

    sealed interface Outcome {
        record Done(Customer customer) implements Outcome {}
        record NotFound(String id) implements Outcome {}
        record NotAllowed(String reason) implements Outcome {}
        record Conflict(String id) implements Outcome {}
        record Rejected(List<Violation> violations) implements Outcome {}
    }
}
