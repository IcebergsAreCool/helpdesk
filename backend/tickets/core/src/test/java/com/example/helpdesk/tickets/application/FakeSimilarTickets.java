package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketTitle;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

public final class FakeSimilarTickets implements SimilarTickets {

    private final List<SolvedTicket> remembered = new ArrayList<>();
    private final List<SimilarTicket> answer = new ArrayList<>();

    public FakeSimilarTickets answering(SimilarTicket... tickets) {
        answer.addAll(List.of(tickets));
        return this;
    }

    @Override
    public boolean remember(SolvedTicket ticket) {
        remembered.removeIf(solved -> solved.id().equals(ticket.id()));
        remembered.add(ticket);
        return true;
    }

    @Override
    public List<SimilarTicket> similarTo(TicketTitle title, Description description, int limit) {
        return answer.stream().limit(limit).toList();
    }

    @Override
    public void forget(Collection<TicketId> tickets) {
        remembered.removeIf(solved -> tickets.contains(solved.id()));
    }

    public List<SolvedTicket> remembered() {
        return List.copyOf(remembered);
    }
}
