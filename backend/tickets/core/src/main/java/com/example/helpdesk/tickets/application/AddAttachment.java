package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.application.Attachments.IncomingFile;
import com.example.helpdesk.tickets.domain.TicketNumber;

public interface AddAttachment {
    AddAttachmentOutcome add(TicketNumber number, IncomingFile file, Actor actor);
}
