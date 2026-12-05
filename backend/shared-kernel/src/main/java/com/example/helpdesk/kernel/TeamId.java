package com.example.helpdesk.kernel;

/** A team of the helpdesk, such as network. */
public record TeamId(String value) {

    public TeamId {
        Ids.check(value, "team ID");
    }

    @Override
    public String toString() {
        return value;
    }
}
