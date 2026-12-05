package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.ContractLevel;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TriageCheck;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Loads what it needs, closes the transaction, waits for the model, and saves
 * the checked suggestion in a new transaction. A transaction never stays open
 * while a model thinks.
 */
public final class SuggestTriageService implements SuggestTriage {

    private final Tickets tickets;
    private final TriageSuggestions suggestions;
    private final CustomerContracts contracts;
    private final TeamMemberships teams;
    private final TriageAdvisor advisor;
    private final TriageCheck check;
    private final UnitOfWork unitOfWork;

    public SuggestTriageService(Tickets tickets, TriageSuggestions suggestions, CustomerContracts contracts,
                                TeamMemberships teams, TriageAdvisor advisor, TriageCheck check,
                                UnitOfWork unitOfWork) {
        this.tickets = tickets;
        this.suggestions = suggestions;
        this.contracts = contracts;
        this.teams = teams;
        this.advisor = advisor;
        this.check = check;
        this.unitOfWork = unitOfWork;
    }

    private record Input(Ticket ticket, ContractLevel contract, Set<TeamId> teams) {}

    @Override
    public void suggest(TicketId id, Actor actor) {
        var loaded = unitOfWork.inTransaction(() -> tickets.byId(id)
                .filter(Ticket::isOpen)
                .filter(ticket -> suggestions.byTicket(id).isEmpty())   // the same event a second time
                .map(ticket -> new Input(ticket, contracts.levelOf(ticket.customer()),
                        teams.teamsServing(ticket.customer()))));
        if (loaded.isEmpty()) {
            return;
        }
        var input = loaded.get();
        var teamList = input.teams().stream().sorted(Comparator.comparing(TeamId::value)).toList();

        var proposal = advisor.propose(new TriageRequest(input.ticket().title(), input.ticket().description(),
                List.of(Category.values()), teamList));

        var suggestion = check.check(proposal, input.ticket(), input.contract(), input.teams());
        if (suggestion.isEmpty()) {
            return;
        }
        unitOfWork.inTransaction(() -> {
            if (suggestions.byTicket(id).isEmpty()) {
                suggestions.save(suggestion);
            }
            return null;
        });
    }
}
