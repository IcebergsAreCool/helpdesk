package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.tickets.application.Visibility.AllOrganizations;
import com.example.helpdesk.tickets.application.Visibility.OneOrganization;
import com.example.helpdesk.tickets.domain.Assigned;
import com.example.helpdesk.tickets.domain.Closed;
import com.example.helpdesk.tickets.domain.New;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
import java.time.Instant;
import java.util.EnumSet;
import java.util.Set;

/** The permission rules that depend on the ticket. Every use case of the module uses them. */
public final class TicketAccess {

    public boolean maySee(Actor actor, Ticket ticket) {
        if (!actor.may(Permission.READ_TICKETS)) {
            return false;
        }
        return switch (Visibility.of(actor)) {
            case OneOrganization(CustomerId customer) -> ticket.customer().equals(customer);
            case AllOrganizations _ -> true;
        };
    }

    public boolean mayWorkOn(Actor actor, Ticket ticket) {
        return actor.may(Permission.RESOLVE_TICKETS)
                && ticket.team().filter(actor.teams()::contains).isPresent();
    }

    public boolean mayComment(Actor actor, Ticket ticket) {
        return maySee(actor, ticket) && actor.may(Permission.COMMENT_ON_TICKETS);
    }

    public boolean mayReopen(Actor actor, Ticket ticket) {
        return maySee(actor, ticket) && actor.may(Permission.REOPEN_TICKETS);
    }

    public boolean mayReview(Actor actor, Ticket ticket) {
        return actor.may(Permission.REVIEW_SUGGESTIONS) && mayWorkOn(actor, ticket);
    }

    /** Similar tickets come from all organizations, so only the helpdesk's staff may see them. */
    public boolean mayFindSimilar(Actor actor) {
        return actor.may(Permission.READ_TICKETS) && Visibility.of(actor) instanceof AllOrganizations;
    }

    /** Internal comments are for the helpdesk's staff only. */
    public boolean seesInternalComments(Actor actor) {
        return actor.isStaff();
    }

    /** Reading a ticket of another team is allowed for staff, and recorded in the audit trail. */
    public boolean readsOutsideOwnTeams(Actor actor, Ticket ticket) {
        return actor.isStaff() && ticket.team().filter(actor.teams()::contains).isEmpty();
    }

    /** The actions the actor may take on the ticket now, for the buttons of the frontend. */
    public Set<TicketAction> actionsOn(Actor actor, Ticket ticket, boolean suggestionToReview, Instant now) {
        var actions = EnumSet.noneOf(TicketAction.class);
        if (!maySee(actor, ticket)) {
            return actions;
        }
        var state = ticket.state();
        if (mayComment(actor, ticket) && (ticket.isOpen() || (state instanceof Resolved && !actor.isStaff()))) {
            actions.add(TicketAction.COMMENT);
            if (seesInternalComments(actor)) {
                actions.add(TicketAction.COMMENT_INTERNALLY);
            }
        }
        if (mayComment(actor, ticket) && ticket.isOpen() && ticket.attachments().size() < Ticket.MAX_ATTACHMENTS) {
            actions.add(TicketAction.ATTACH);
        }
        if (mayWorkOn(actor, ticket)) {
            switch (state) {
                case Assigned _ -> actions.addAll(Set.of(TicketAction.WAIT_FOR_CUSTOMER, TicketAction.RESOLVE));
                case WaitingForCustomer _ -> actions.add(TicketAction.RESOLVE);
                case New _, Resolved _, Closed _ -> { }
            }
        }
        if (mayReopen(actor, ticket) && ticket.canBeReopenedAt(now)) {
            actions.add(TicketAction.REOPEN);
        }
        if (actor.isStaff() && actor.may(Permission.REASSIGN_TICKETS) && ticket.isOpen()) {
            actions.add(TicketAction.REASSIGN);
        }
        if (suggestionToReview && ticket.isOpen() && mayReview(actor, ticket)) {
            actions.add(TicketAction.REVIEW_SUGGESTION);
        }
        if (mayFindSimilar(actor)) {
            actions.add(TicketAction.FIND_SIMILAR);
        }
        return actions;
    }
}
