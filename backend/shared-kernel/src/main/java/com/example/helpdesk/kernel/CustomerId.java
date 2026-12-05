package com.example.helpdesk.kernel;

/** A customer organization, such as acme. */
public record CustomerId(String value) {

    public CustomerId {
        Ids.check(value, "customer ID");
    }

    @Override
    public String toString() {
        return value;
    }
}
