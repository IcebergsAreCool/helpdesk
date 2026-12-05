package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.Attachments.StoredFile;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.net.URI;
import java.time.Duration;
import java.util.Optional;

public final class GetAttachmentLinkService implements GetAttachmentLink {

    static final Duration VALID_FOR = Duration.ofMinutes(5);

    private final Tickets tickets;
    private final Attachments attachments;
    private final TicketAccess access;
    private final UnitOfWork unitOfWork;

    public GetAttachmentLinkService(Tickets tickets, Attachments attachments, TicketAccess access,
                                    UnitOfWork unitOfWork) {
        this.tickets = tickets;
        this.attachments = attachments;
        this.access = access;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public Optional<URI> linkTo(TicketNumber number, String key, Actor actor) {
        var file = unitOfWork.inTransaction(() -> tickets.byNumber(number)
                .filter(ticket -> access.maySee(actor, ticket))
                .flatMap(ticket -> ticket.attachments().stream()
                        .filter(attachment -> attachment.key().equals(key))
                        .findFirst()));
        return file.map(attachment -> attachments.downloadLink(new StoredFile(attachment.key(),
                attachment.name(), attachment.type(), attachment.size(), attachment.sha256()), VALID_FOR));
    }
}
