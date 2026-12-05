package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.NewTicket;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketTitle;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

public final class CreateTicketService implements CreateTicket {

    private final Tickets tickets;
    private final TicketEvents events;
    private final CustomerContracts contracts;
    private final CriticalPriorityPolicy criticalPriority;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public CreateTicketService(Tickets tickets, TicketEvents events, CustomerContracts contracts,
                               CriticalPriorityPolicy criticalPriority, AuditTrail audit,
                               UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.events = events;
        this.contracts = contracts;
        this.criticalPriority = criticalPriority;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public CreateTicketOutcome create(CreateTicketCommand command, Actor actor) {
        var violations = new ArrayList<Violation>();
        var title = Values.parse("title", command.title(), TicketTitle::new, violations);
        var description = Values.parse("description", command.description(), Description::new, violations);
        var category = Values.parse("category", command.category(), Category::parse, violations);
        var priority = Values.parse("priority", command.priority(), Priority::parse, violations);
        var customer = actor.organization();
        if (customer.isEmpty()) {
            violations.add(new Violation("customer", "customer.missing",
                    "A ticket is always opened for a customer organization."));
        }

        return unitOfWork.inTransaction(() -> {
            if (customer.isPresent() && category.isPresent() && priority.isPresent()) {
                var level = contracts.levelOf(customer.get());
                criticalPriority.check(priority.get(), category.get(), level)
                        .ifPresent(violations::add);
            }
            if (!violations.isEmpty()) {
                return new Rejected(List.copyOf(violations));
            }
            var ticket = Ticket.open(tickets.nextId(), tickets.nextNumber(),
                    new NewTicket(customer.orElseThrow(), actor.user(), title.orElseThrow(),
                            description.orElseThrow(), category.orElseThrow(), priority.orElseThrow()),
                    clock.instant());
            tickets.add(ticket);
            events.publish(ticket.pullEvents());
            audit.record(actor, "ticket.created", ticket.number());
            return new Created(ticket.number());
        });
    }
}
