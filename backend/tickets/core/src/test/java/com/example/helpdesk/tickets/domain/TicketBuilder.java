package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Creates a valid ticket with sensible defaults. Each test states only what matters to it. */
public final class TicketBuilder {

    private CustomerId customer = new CustomerId("acme");
    private Category category = Category.NETWORK;
    private Priority priority = Priority.NORMAL;
    private TicketState state = new New();
    private Assigned responsible = null;
    private final List<Comment> comments = new ArrayList<>();
    private final List<Attachment> attachments = new ArrayList<>();

    public static TicketBuilder aTicket() {
        return new TicketBuilder();
    }

    public TicketBuilder of(String customer) {
        this.customer = new CustomerId(customer);
        return this;
    }

    public TicketBuilder about(Category category) {
        this.category = category;
        return this;
    }

    public TicketBuilder withPriority(Priority priority) {
        this.priority = priority;
        return this;
    }

    public TicketBuilder assignedTo(String team, String agent) {
        responsible = new Assigned(new TeamId(team), new AgentId(agent));
        state = responsible;
        return this;
    }

    public TicketBuilder waitingForCustomerSince(Instant since) {
        if (responsible == null) {
            assignedTo("network", "agent-0815");
        }
        state = new WaitingForCustomer(since);
        return this;
    }

    public TicketBuilder resolvedAt(Instant at) {
        if (responsible == null) {
            assignedTo("network", "agent-0815");
        }
        state = new Resolved(at, "Restarted the router.");
        return this;
    }

    public TicketBuilder closedAt(Instant at) {
        if (responsible == null) {
            assignedTo("network", "agent-0815");
        }
        state = new Closed(at, "Restarted the router.");
        return this;
    }

    public TicketBuilder withComment(Comment comment) {
        comments.add(comment);
        return this;
    }

    public TicketBuilder withAttachments(int count) {
        for (var i = 0; i < count; i++) {
            attachments.add(new Attachment("key-" + i, "file-" + i + ".png", "image/png", 1_000,
                    "0".repeat(64), new UserId("contact-1"), Instant.parse("2026-11-02T08:05:00Z")));
        }
        return this;
    }

    public Ticket build() {
        return Ticket.restore(new TicketSnapshot(new TicketId(UUID.randomUUID()),
                TestNumbers.next(), customer, new UserId("contact-1"),
                Instant.parse("2026-11-02T08:00:00Z"), new TicketTitle("VPN is down"),
                new Description("Since this morning, nobody can connect."),
                category, priority, state, Optional.ofNullable(responsible),
                comments, attachments, 0));
    }
}
