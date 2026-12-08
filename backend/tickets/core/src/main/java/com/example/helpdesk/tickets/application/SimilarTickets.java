package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketTitle;
import java.util.Collection;
import java.util.List;

/** Remembers solved tickets, and finds those with a similar problem. */
public interface SimilarTickets {

    /**
     * Stores the embedding of a solved ticket, replacing an earlier one. False if the model gave no answer: the
     * embedding is then still missing. Calls a model; never inside a transaction.
     */
    boolean remember(SolvedTicket ticket);

    /**
     * Finds solved tickets of all organizations whose problem is similar; none if the model gave no answer. Calls a
     * model; never inside a transaction.
     */
    List<SimilarTicket> similarTo(TicketTitle title, Description description, int limit);

    /** Deletes the embeddings of these tickets, for example after a contact was erased. */
    void forget(Collection<TicketId> tickets);

    record SolvedTicket(TicketId id, TicketTitle title, Description description, String solution) {}

    record SimilarTicket(TicketNumber number, String title, String solution) {}
}
