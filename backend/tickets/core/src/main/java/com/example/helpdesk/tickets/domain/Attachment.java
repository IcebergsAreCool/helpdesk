package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Objects;

/** A file attached to a ticket. The file itself is in object storage, under its key. */
public record Attachment(String key, String name, String type, long size, String sha256,
                         UserId addedBy, Instant addedAt) {

    public Attachment {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(sha256, "sha256");
        Objects.requireNonNull(addedBy, "addedBy");
        Objects.requireNonNull(addedAt, "addedAt");
    }
}
