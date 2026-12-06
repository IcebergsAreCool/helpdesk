package com.example.helpdesk.platform.messaging;

/** A payload that is not an event at all. No retry helps: it goes to the dead-letter topic at once. */
public class UnreadableEvent extends RuntimeException {

    public UnreadableEvent(String message, Throwable cause) {
        super(message, cause);
    }
}
