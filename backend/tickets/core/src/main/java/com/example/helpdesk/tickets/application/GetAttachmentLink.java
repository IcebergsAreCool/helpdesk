package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.net.URI;
import java.util.Optional;

public interface GetAttachmentLink {

    /** A link that works for a few minutes, or empty if the actor may not see the ticket or the file does not exist. */
    Optional<URI> linkTo(TicketNumber number, String key, Actor actor);
}
