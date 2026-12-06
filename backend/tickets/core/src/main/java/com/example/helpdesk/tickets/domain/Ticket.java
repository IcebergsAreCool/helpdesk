package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * The ticket aggregate. Every change is a method named after the business
 * action; each one checks the rules, changes the state, and records an event.
 */
public final class Ticket {

    public static final int MAX_ATTACHMENTS = 10;
    public static final Duration REOPEN_PERIOD = Duration.ofDays(14);

    private final TicketId id;
    private final TicketNumber number;
    private final CustomerId customer;
    private final UserId reporter;
    private final Instant createdAt;
    private final TicketTitle title;
    private final Description description;
    private Category category;
    private Priority priority;
    private TicketState state;
    private Assigned responsible;            // null until the first assignment
    private final List<Comment> comments;
    private final List<Attachment> attachments;
    private final long version;
    private final List<TicketEvent> newEvents = new ArrayList<>();

    private Ticket(TicketId id, TicketNumber number, CustomerId customer, UserId reporter,
                   Instant createdAt, TicketTitle title, Description description, Category category,
                   Priority priority, TicketState state, Assigned responsible, List<Comment> comments,
                   List<Attachment> attachments, long version) {
        this.id = Objects.requireNonNull(id, "id");
        this.number = Objects.requireNonNull(number, "number");
        this.customer = Objects.requireNonNull(customer, "customer");
        this.reporter = Objects.requireNonNull(reporter, "reporter");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt");
        this.title = Objects.requireNonNull(title, "title");
        this.description = Objects.requireNonNull(description, "description");
        this.category = Objects.requireNonNull(category, "category");
        this.priority = Objects.requireNonNull(priority, "priority");
        this.state = Objects.requireNonNull(state, "state");
        this.responsible = responsible;
        this.comments = new ArrayList<>(comments);
        this.attachments = new ArrayList<>(attachments);
        this.version = version;
    }

    // --- Creating, storing, and loading ---------------------------------------

    public static Ticket open(TicketId id, TicketNumber number, NewTicket data, Instant now) {
        var ticket = new Ticket(id, number, data.customer(), data.reporter(), now,
                data.title(), data.description(), data.category(), data.priority(),
                new New(), null, List.of(), List.of(), 0);
        ticket.record(new TicketCreated(id, number, data.customer(),
                data.category(), data.priority(), now));
        return ticket;
    }

    /** Creates a ticket from stored data, without recording any events. Only for the persistence adapter. */
    public static Ticket restore(TicketSnapshot snapshot) {
        return new Ticket(snapshot.id(), snapshot.number(), snapshot.customer(), snapshot.reporter(),
                snapshot.createdAt(), snapshot.title(), snapshot.description(), snapshot.category(),
                snapshot.priority(), snapshot.state(), snapshot.responsible().orElse(null),
                snapshot.comments(), snapshot.attachments(), snapshot.version());
    }

    public TicketSnapshot snapshot() {
        return new TicketSnapshot(id, number, customer, reporter, createdAt, title, description,
                category, priority, state, Optional.ofNullable(responsible), comments, attachments, version);
    }

    // --- Behavior -------------------------------------------------------------

    /** Records the team and agent that the Teams module chose. */
    public void assign(TeamId team, AgentId agent) {
        var assignment = new Assigned(team, agent);
        switch (state) {
            case New _, Assigned _ -> state = assignment;
            case WaitingForCustomer _ -> { }   // keeps waiting; the reply goes to the new agent
            case Resolved _, Closed _ -> throw new TicketNotOpen(number, state);
        }
        responsible = assignment;
    }

    public void addComment(Comment comment) {
        var accepted = switch (state) {
            case New _, Assigned _, WaitingForCustomer _ -> true;
            case Resolved _ -> comment.authorKind() == AuthorKind.CUSTOMER;
            case Closed _ -> false;
        };
        if (!accepted) {
            throw new TicketNotOpen(number, state);
        }
        var firstAnswer = comment.isAnswerToCustomer()
                && comments.stream().noneMatch(Comment::isAnswerToCustomer);
        comments.add(comment);
        if (firstAnswer) {
            record(new FirstResponseGiven(id, new AgentId(comment.author().value()), comment.writtenAt()));
        }
        if (comment.authorKind() == AuthorKind.CUSTOMER && state instanceof WaitingForCustomer) {
            state = responsible;
            record(new CustomerReplied(id, comment.writtenAt()));
        }
    }

    public void waitForCustomer(Instant now) {
        switch (state) {
            case Assigned _ -> {
                state = new WaitingForCustomer(now);
                record(new TicketWaitingForCustomer(id, now));
            }
            case WaitingForCustomer _ -> { }   // already waiting
            case New _ -> throw new TicketNotAssigned(number);
            case Resolved _, Closed _ -> throw new TicketNotOpen(number, state);
        }
    }

    public void resolve(String solution, AgentId by, Instant now) {
        var assignment = switch (state) {
            case Assigned assigned        -> assigned;
            case WaitingForCustomer _     -> responsible;
            case New _                    -> throw new TicketNotAssigned(number);
            case Resolved _, Closed _     -> throw new TicketNotOpen(number, state);
        };
        if (solution == null || solution.isBlank()) {
            throw new SolutionRequired(number);
        }
        state = new Resolved(now, solution.strip());
        record(new TicketResolved(id, customer, assignment.team(), by, now));
    }

    public void reopen(Instant now, String reason) {
        if (!(state instanceof Resolved(Instant resolvedAt, String _))) {
            throw new TicketNotResolved(number, state);
        }
        if (now.isAfter(resolvedAt.plus(REOPEN_PERIOD))) {
            throw new ReopenPeriodExpired(number, resolvedAt.plus(REOPEN_PERIOD));
        }
        state = responsible;
        record(new TicketReopened(id, reason, now));
    }

    /** Closes a resolved ticket for good, once the period for reopening it has passed. */
    public void close(Instant now) {
        if (!(state instanceof Resolved(Instant _, String solution))) {
            throw new TicketNotResolved(number, state);
        }
        state = new Closed(now, solution);
        record(new TicketClosed(id, now));
    }

    /** Checks that another file may be attached, before the file is stored. */
    public void checkAttachmentAllowed() {
        if (!isOpen()) {
            throw new TicketNotOpen(number, state);
        }
        if (attachments.size() >= MAX_ATTACHMENTS) {
            throw new AttachmentLimitReached(number, MAX_ATTACHMENTS);
        }
    }

    public void attach(Attachment attachment) {
        checkAttachmentAllowed();
        attachments.add(attachment);
    }

    /**
     * Changes the category and priority, and asks for the ticket to be moved to
     * another team. The Teams module decides who works on it there.
     */
    public void reclassify(Category newCategory, Priority newPriority, Optional<TeamId> moveTo, Instant now) {
        if (!isOpen()) {
            throw new TicketNotOpen(number, state);
        }
        var otherTeam = moveTo.filter(team -> !team().equals(Optional.of(team)));
        if (newCategory == category && newPriority == priority && otherTeam.isEmpty()) {
            return;
        }
        category = newCategory;
        priority = newPriority;
        record(new TicketReclassified(id, newCategory, newPriority, otherTeam, now));
    }

    // --- Events ---------------------------------------------------------------

    private void record(TicketEvent event) {
        newEvents.add(event);
    }

    public List<TicketEvent> pullEvents() {
        var events = List.copyOf(newEvents);
        newEvents.clear();
        return events;
    }

    // --- Reading --------------------------------------------------------------

    public boolean isOpen() {
        return switch (state) {
            case New _, Assigned _, WaitingForCustomer _ -> true;
            case Resolved _, Closed _ -> false;
        };
    }

    /** Whether a resolved ticket may still be reopened at the given time. */
    public boolean canBeReopenedAt(Instant now) {
        return state instanceof Resolved(Instant resolvedAt, String _)
                && !now.isAfter(resolvedAt.plus(REOPEN_PERIOD));
    }

    /** The team that is responsible for the ticket, if it was assigned. */
    public Optional<TeamId> team() {
        return Optional.ofNullable(responsible).map(Assigned::team);
    }

    /** The agent that is responsible for the ticket, if it was assigned. */
    public Optional<AgentId> agent() {
        return Optional.ofNullable(responsible).map(Assigned::agent);
    }

    public TicketId id() { return id; }
    public TicketNumber number() { return number; }
    public CustomerId customer() { return customer; }
    public UserId reporter() { return reporter; }
    public Instant createdAt() { return createdAt; }
    public TicketTitle title() { return title; }
    public Description description() { return description; }
    public Category category() { return category; }
    public Priority priority() { return priority; }
    public TicketState state() { return state; }
    public List<Comment> comments() { return List.copyOf(comments); }
    public List<Attachment> attachments() { return List.copyOf(attachments); }
    public long version() { return version; }
}
