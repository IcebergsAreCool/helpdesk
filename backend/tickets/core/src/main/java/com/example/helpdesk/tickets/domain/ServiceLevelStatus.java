package com.example.helpdesk.tickets.domain;

/** What the Service levels module reported about a ticket's deadlines, as the Tickets module keeps it. */
public enum ServiceLevelStatus {
    ON_TRACK, AT_RISK, MISSED;

    /** A warning never goes back: a missed deadline stays missed. */
    public ServiceLevelStatus worst(ServiceLevelStatus other) {
        return other.ordinal() > ordinal() ? other : this;
    }
}
