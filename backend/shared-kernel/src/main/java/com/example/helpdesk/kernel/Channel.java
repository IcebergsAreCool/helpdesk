package com.example.helpdesk.kernel;

/** The way in through which an actor reached the application. */
public enum Channel {
    /** The helpdesk's own React app. */
    WEB,
    /** The versioned REST API for partners' systems. */
    PARTNER_API,
    /** The MCP server, used by AI agents that act for a user. */
    MCP,
    /** A domain event from another module. */
    EVENT,
    /** A scheduled job of the application itself. */
    JOB
}
