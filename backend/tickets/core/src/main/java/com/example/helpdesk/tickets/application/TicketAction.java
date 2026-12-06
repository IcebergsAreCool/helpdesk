package com.example.helpdesk.tickets.application;

/** What a user may do with a ticket right now. The frontend shows one button for each. */
public enum TicketAction {
    COMMENT("comment"),
    COMMENT_INTERNALLY("comment-internally"),
    ATTACH("attach"),
    WAIT_FOR_CUSTOMER("wait-for-customer"),
    RESOLVE("resolve"),
    REOPEN("reopen"),
    REASSIGN("reassign"),
    REVIEW_SUGGESTION("review-suggestion"),
    FIND_SIMILAR("find-similar");

    private final String code;

    TicketAction(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}
