package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Objects;

/** A comment on a ticket. Internal comments are for the helpdesk only, and a customer's comment is never internal. */
public record Comment(UserId author, AuthorKind authorKind, CommentText text, Instant writtenAt, boolean internal) {

    public Comment {
        Objects.requireNonNull(author, "author");
        Objects.requireNonNull(authorKind, "authorKind");
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(writtenAt, "writtenAt");
        if (internal && authorKind == AuthorKind.CUSTOMER) {
            throw new InvalidValue("comment.internal-by-customer", "A customer's comment is never internal.");
        }
    }

    /** A comment that the customer can read and that answers them. */
    boolean isAnswerToCustomer() {
        return authorKind == AuthorKind.AGENT && !internal;
    }
}
