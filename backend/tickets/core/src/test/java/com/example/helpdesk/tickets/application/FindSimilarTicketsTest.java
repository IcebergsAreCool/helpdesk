package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome.Found;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.SimilarTickets.SimilarTicket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import org.junit.jupiter.api.Test;

class FindSimilarTicketsTest {

    private final InMemoryTickets tickets = new InMemoryTickets();
    private final FakeSimilarTickets similar = new FakeSimilarTickets()
            .answering(new SimilarTicket(new TicketNumber("HD-000042"), "VPN drops", "Updated the client."));
    private final FindSimilarTickets findSimilar = new FindSimilarTicketsService(tickets, similar, new TicketAccess(),
            new DirectUnitOfWork());

    @Test
    void staff_see_similar_tickets_of_all_organizations() {
        var ticket = tickets.store(aTicket().of("acme").build());

        var outcome = findSimilar.find(ticket.number(), anAgent("agent-0815").build());

        assertThat(outcome).isInstanceOfSatisfying(Found.class, found ->
                assertThat(found.tickets()).extracting(SimilarTicket::title).containsExactly("VPN drops"));
    }

    @Test
    void a_customer_contact_never_sees_them() {
        var ticket = tickets.store(aTicket().of("acme").build());

        var outcome = findSimilar.find(ticket.number(), aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOf(NotAllowed.class);
    }
}
