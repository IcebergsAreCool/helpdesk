package com.example.helpdesk.kernel;

/** A person or system, as Keycloak knows them: the subject of the token. */
public record UserId(String value) {

    public UserId {
        Ids.check(value, "user ID");
    }

    @Override
    public String toString() {
        return value;
    }
}
