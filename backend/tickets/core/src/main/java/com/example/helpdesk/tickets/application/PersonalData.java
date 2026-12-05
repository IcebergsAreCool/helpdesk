package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.util.List;

/** Removes a contact's personal data from the module's tables. */
public interface PersonalData {

    /** Replaces the contact in tickets and comments, and returns the tickets that were affected. */
    List<TicketId> eraseContact(UserId contact);
}
