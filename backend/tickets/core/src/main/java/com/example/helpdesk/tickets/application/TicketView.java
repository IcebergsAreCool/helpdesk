package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.domain.Attachment;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketStatus;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * A ticket as one actor may see it: only the comments they may read, the
 * suggestion only for staff, and the actions they may take.
 */
public record TicketView(TicketId id, TicketNumber number, String title, String description, Category category,
                         Priority priority, TicketStatus status, Optional<String> solution,
                         CustomerId customer, UserId reporter, Optional<TeamId> team, Optional<AgentId> agent,
                         Instant createdAt, List<Comment> comments, List<Attachment> attachments,
                         ServiceLevelStatus serviceLevel, Optional<TriageSuggestion> suggestion,
                         Set<TicketAction> actions, long version) {
}
