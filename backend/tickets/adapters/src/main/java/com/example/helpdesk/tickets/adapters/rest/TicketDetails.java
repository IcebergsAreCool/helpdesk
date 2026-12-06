package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.TicketAction;
import com.example.helpdesk.tickets.application.TicketView;
import com.example.helpdesk.tickets.domain.Attachment;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * A ticket for the web app's detail page. {@code actions} lists what the user
 * may do now, so the page shows only buttons that work. The version travels
 * in the {@code ETag} header. A value that may be missing is an Optional,
 * which the API description shows as a value or null.
 */
public record TicketDetails(
        UUID id,
        String number,
        String title,
        String description,
        String category,
        String priority,
        String status,
        Optional<String> solution,
        String customer,
        String reporter,
        Optional<String> team,
        Optional<String> agent,
        Instant createdAt,
        String serviceLevel,
        List<CommentDetails> comments,
        List<AttachmentDetails> attachments,
        Optional<SuggestionDetails> suggestion,
        List<String> actions) {

    public record CommentDetails(String author, String authorKind, String text, Instant writtenAt, boolean internal) {

        static CommentDetails from(Comment comment) {
            return new CommentDetails(comment.author().value(), comment.authorKind().name(), comment.text().value(),
                    comment.writtenAt(), comment.internal());
        }
    }

    public record AttachmentDetails(String key, String name, String type, long size, String addedBy, Instant addedAt) {

        static AttachmentDetails from(Attachment attachment) {
            return new AttachmentDetails(attachment.key(), attachment.name(), attachment.type(), attachment.size(),
                    attachment.addedBy().value(), attachment.addedAt());
        }
    }

    /** The model's suggestion; only staff receive it. */
    public record SuggestionDetails(Optional<String> category, Optional<String> priority, Optional<String> team,
                                    Optional<String> summary, boolean reviewed) {

        static SuggestionDetails from(TriageSuggestion suggestion) {
            return new SuggestionDetails(suggestion.category().map(Enum::name),
                    suggestion.priority().map(Enum::name), suggestion.team().map(TeamId::value),
                    suggestion.summary(), suggestion.isReviewed());
        }
    }

    static TicketDetails from(TicketView view) {
        return new TicketDetails(view.id().value(), view.number().value(), view.title(), view.description(),
                view.category().name(), view.priority().name(), view.status().name(), view.solution(),
                view.customer().value(), view.reporter().value(), view.team().map(TeamId::value),
                view.agent().map(AgentId::value), view.createdAt(), view.serviceLevel().name(),
                view.comments().stream().map(CommentDetails::from).toList(),
                view.attachments().stream().map(AttachmentDetails::from).toList(),
                view.suggestion().map(SuggestionDetails::from),
                view.actions().stream().map(TicketAction::code).sorted().toList());
    }
}
