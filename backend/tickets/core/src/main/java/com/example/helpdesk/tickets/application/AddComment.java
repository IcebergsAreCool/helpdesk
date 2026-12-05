package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface AddComment {
    AddCommentOutcome add(AddCommentCommand command, Actor actor);
}
