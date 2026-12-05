package com.example.helpdesk.kernel;

/**
 * The names of the permissions, as client roles of the helpdesk client in
 * Keycloak. Constants, so that {@code @RolesAllowed} can use them.
 */
public final class Permissions {

    public static final String CREATE_TICKETS = "ticket:create";
    public static final String READ_TICKETS = "ticket:read";
    public static final String COMMENT_ON_TICKETS = "ticket:comment";
    public static final String RESOLVE_TICKETS = "ticket:resolve";
    public static final String REOPEN_TICKETS = "ticket:reopen";
    public static final String REASSIGN_TICKETS = "ticket:reassign";
    public static final String PRIORITIZE_TICKETS = "ticket:prioritize";
    public static final String REVIEW_SUGGESTIONS = "suggestion:review";
    public static final String MAINTAIN_CONTRACTS = "contract:maintain";
    public static final String MAINTAIN_TEAMS = "team:maintain";
    public static final String READ_AUDIT = "audit:read";

    private Permissions() {}
}
