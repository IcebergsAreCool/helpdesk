package com.example.helpdesk.kernel;

/** An OAuth client that acts for a user or for itself, such as a partner system or an AI assistant. */
public record ClientId(String value) {

    public ClientId {
        Ids.check(value, "client ID");
    }

    @Override
    public String toString() {
        return value;
    }
}
