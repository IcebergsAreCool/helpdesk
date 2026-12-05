package com.example.helpdesk.customers.application;

import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.kernel.ActorBuilder.someone;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.customers.application.MaintainCustomers.ContractInput;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.Done;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.NotAllowed;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome.Rejected;
import com.example.helpdesk.customers.application.MaintainCustomers.TargetsInput;
import com.example.helpdesk.customers.domain.ContactErased;
import com.example.helpdesk.customers.domain.ContractChanged;
import com.example.helpdesk.customers.domain.CustomerEvent;
import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.Permission;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class MaintainCustomersTest {

    private final List<CustomerEvent> published = new ArrayList<>();
    private final MaintainCustomers customers = new MaintainCustomersService(new InMemoryCustomers(), published::addAll,
            new DirectUnitOfWork(), MutableClock.at("2026-11-02T09:00:00Z"));
    private final com.example.helpdesk.kernel.Actor admin = someone("admin-1").with(Permission.MAINTAIN_CONTRACTS).build();

    static ContractInput standardContract() {
        var targets = new TargetsInput("PT4H", "PT16H");
        return new ContractInput("STANDARD", "Europe/Berlin", "09:00", "17:00",
                Set.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY"), Set.of("2026-12-25"),
                Map.of("LOW", targets, "NORMAL", targets, "HIGH", new TargetsInput("PT1H", "PT8H"),
                        "CRITICAL", new TargetsInput("PT15M", "PT4H")));
    }

    @Test
    void registering_a_customer_publishes_its_contract() {
        var outcome = customers.register("acme", "ACME Corporation", standardContract(), admin);

        assertThat(outcome).isInstanceOf(Done.class);
        assertThat(published).singleElement().isInstanceOf(ContractChanged.class);
    }

    @Test
    void every_problem_with_the_contract_is_reported() {
        var broken = new ContractInput("GOLD", "Mars/Olympus", "17:00", "nine", Set.of(), Set.of(), Map.of());

        var outcome = customers.register("acme", "ACME Corporation", broken, admin);

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.code())
                        .contains("level.unknown", "zone.unknown", "time.format"));
    }

    @Test
    void erasing_a_contact_tells_the_other_modules() {
        customers.register("acme", "ACME Corporation", standardContract(), admin);
        customers.addContact("acme", "contact-1", "Jane Doe", "jane@acme.example", admin);

        customers.eraseContact("acme", "contact-1", admin);

        assertThat(published).last().isInstanceOf(ContactErased.class);
        assertThat(customers.get("acme", admin).orElseThrow().contacts()).isEmpty();
    }

    @Test
    void only_contract_administrators_maintain_customers() {
        assertThat(customers.register("acme", "ACME", standardContract(), anAgent("agent-0815").build()))
                .isInstanceOf(NotAllowed.class);
    }
}
