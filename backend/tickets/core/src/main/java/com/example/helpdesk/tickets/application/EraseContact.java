package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UserId;

/** Removes a contact's personal data from tickets, comments, and embeddings. Started by ContactErased. */
public interface EraseContact {
    void erase(UserId contact, Actor actor);
}
