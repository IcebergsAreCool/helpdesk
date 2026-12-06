package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.domain.Assigned;
import com.example.helpdesk.tickets.domain.Attachment;
import com.example.helpdesk.tickets.domain.AuthorKind;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Closed;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.CommentText;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.New;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketSnapshot;
import com.example.helpdesk.tickets.domain.TicketState;
import com.example.helpdesk.tickets.domain.TicketTitle;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Turns a ticket's snapshot into entities and back. Most of it is copying fields. */
final class TicketMapper {

    private TicketMapper() {}

    static void copy(TicketSnapshot snapshot, TicketEntity entity) {
        entity.id = snapshot.id().value();
        entity.number = snapshot.number().value();
        entity.customerId = snapshot.customer().value();
        entity.reporterId = snapshot.reporter().value();
        entity.title = snapshot.title().value();
        entity.description = snapshot.description().value();
        entity.category = snapshot.category().name();
        entity.priority = snapshot.priority().name();
        entity.createdAt = snapshot.createdAt();
        entity.teamId = snapshot.responsible().map(assigned -> assigned.team().value()).orElse(null);
        entity.agentId = snapshot.responsible().map(assigned -> assigned.agent().value()).orElse(null);
        copyState(snapshot.state(), entity);
        addNewComments(snapshot, entity);
        addNewAttachments(snapshot, entity);
    }

    static void copyState(TicketState state, TicketEntity entity) {
        entity.waitingSince = null;
        entity.resolvedAt = null;
        entity.solution = null;
        entity.closedAt = null;
        switch (state) {
            case New _ -> entity.state = "NEW";
            case Assigned _ -> entity.state = "ASSIGNED";
            case WaitingForCustomer(Instant since) -> {
                entity.state = "WAITING_FOR_CUSTOMER";
                entity.waitingSince = since;
            }
            case Resolved(Instant at, String solution) -> {
                entity.state = "RESOLVED";
                entity.resolvedAt = at;
                entity.solution = solution;
            }
            case Closed(Instant at, String solution) -> {
                entity.state = "CLOSED";
                entity.closedAt = at;
                entity.solution = solution;
            }
        }
    }

    static TicketState state(TicketEntity entity) {
        return switch (entity.state) {
            case "NEW" -> new New();
            case "ASSIGNED" -> new Assigned(new TeamId(entity.teamId), new AgentId(entity.agentId));
            case "WAITING_FOR_CUSTOMER" -> new WaitingForCustomer(entity.waitingSince);
            case "RESOLVED" -> new Resolved(entity.resolvedAt, entity.solution);
            case "CLOSED" -> new Closed(entity.closedAt, entity.solution);
            default -> throw new IllegalStateException("Unknown ticket state: " + entity.state);
        };
    }

    static Ticket toDomain(TicketEntity entity) {
        Optional<Assigned> responsible = entity.teamId == null
                ? Optional.empty()
                : Optional.of(new Assigned(new TeamId(entity.teamId), new AgentId(entity.agentId)));
        return Ticket.restore(new TicketSnapshot(
                new TicketId(entity.id),
                new TicketNumber(entity.number),
                new CustomerId(entity.customerId),
                new UserId(entity.reporterId),
                entity.createdAt,
                new TicketTitle(entity.title),
                new Description(entity.description),
                Category.valueOf(entity.category),
                Priority.valueOf(entity.priority),
                state(entity),
                responsible,
                entity.comments.stream().map(TicketMapper::comment).toList(),
                entity.attachments.stream().map(TicketMapper::attachment).toList(),
                entity.version));
    }

    /** Comments are only ever added, so every comment beyond the stored ones is new. */
    private static void addNewComments(TicketSnapshot snapshot, TicketEntity entity) {
        var comments = snapshot.comments();
        for (var position = entity.comments.size(); position < comments.size(); position++) {
            var comment = comments.get(position);
            var row = new CommentEntity();
            row.id = UUID.randomUUID();
            row.ticket = entity;
            row.position = position;
            row.authorId = comment.author().value();
            row.authorKind = comment.authorKind().name();
            row.text = comment.text().value();
            row.internal = comment.internal();
            row.createdAt = comment.writtenAt();
            entity.comments.add(row);
        }
    }

    private static void addNewAttachments(TicketSnapshot snapshot, TicketEntity entity) {
        var attachments = snapshot.attachments();
        for (var position = entity.attachments.size(); position < attachments.size(); position++) {
            var attachment = attachments.get(position);
            var row = new AttachmentEntity();
            row.key = attachment.key();
            row.ticket = entity;
            row.position = position;
            row.name = attachment.name();
            row.type = attachment.type();
            row.size = attachment.size();
            row.sha256 = attachment.sha256();
            row.addedBy = attachment.addedBy().value();
            row.addedAt = attachment.addedAt();
            entity.attachments.add(row);
        }
    }

    private static Comment comment(CommentEntity row) {
        return new Comment(new UserId(row.authorId), AuthorKind.valueOf(row.authorKind),
                new CommentText(row.text), row.createdAt, row.internal);
    }

    private static Attachment attachment(AttachmentEntity row) {
        return new Attachment(row.key, row.name, row.type, row.size, row.sha256,
                new UserId(row.addedBy), row.addedAt);
    }
}
