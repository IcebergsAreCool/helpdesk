package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.ContractLevel;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.TicketCreated;
import org.junit.jupiter.api.Test;

class CreateTicketTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final RecordingTicketEvents events = new RecordingTicketEvents();
    private final RecordingAuditTrail audit = new RecordingAuditTrail();
    private final InMemoryCustomerContracts contracts = new InMemoryCustomerContracts()
            .with("acme", ContractLevel.STANDARD)
            .with("initech", ContractLevel.PREMIUM);
    private final CreateTicket createTicket = new CreateTicketService(tickets, events, contracts,
            new CriticalPriorityPolicy(), audit, new DirectUnitOfWork(), clock);

    @Test
    void a_contact_opens_a_ticket_for_their_organization() {
        var outcome = createTicket.create(new CreateTicketCommand("VPN is down", "Nobody can connect.", "network", "high"),
                aContact("contact-1", "acme").build());

        var number = ((Created) outcome).number();
        var ticket = tickets.byNumber(number).orElseThrow();
        assertThat(ticket.customer().value()).isEqualTo("acme");
        assertThat(ticket.reporter().value()).isEqualTo("contact-1");
        assertThat(events.published()).singleElement().isInstanceOf(TicketCreated.class);
        assertThat(audit.entries()).singleElement().extracting(RecordingAuditTrail.Entry::action).isEqualTo("ticket.created");
    }

    @Test
    void every_problem_with_the_input_is_reported_at_once() {
        var outcome = createTicket.create(new CreateTicketCommand("VPN", "", "coffee", "urgent"),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.field() + ":" + v.code()).containsExactly(
                        "title:title.length", "description:description.missing",
                        "category:category.unknown", "priority:priority.unknown"));
        assertThat(events.published()).isEmpty();
    }

    @Test
    void critical_priority_is_refused_for_a_printer_problem_of_a_standard_contract() {
        var outcome = createTicket.create(new CreateTicketCommand("Printer jams", "Every second page.", "HARDWARE", "CRITICAL"),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.code()).containsExactly("priority.critical-not-allowed"));
    }

    @Test
    void critical_priority_is_accepted_for_a_premium_contract() {
        var outcome = createTicket.create(new CreateTicketCommand("Printer jams", "Every second page.", "HARDWARE", "CRITICAL"),
                aContact("contact-9", "initech").build());

        assertThat(outcome).isInstanceOf(Created.class);
    }

    @Test
    void an_unknown_customer_gets_the_most_restrictive_contract() {
        var outcome = createTicket.create(new CreateTicketCommand("Printer jams", "Every second page.", "HARDWARE", "CRITICAL"),
                aContact("contact-2", "newcomer").build());

        assertThat(outcome).isInstanceOf(Rejected.class);
    }

    @Test
    void a_ticket_is_always_opened_for_a_customer_organization() {
        var outcome = createTicket.create(new CreateTicketCommand("VPN is down", "Nobody can connect.", "NETWORK", "NORMAL"),
                anAgent("agent-0815").build());

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.code()).containsExactly("customer.missing"));
    }
}
