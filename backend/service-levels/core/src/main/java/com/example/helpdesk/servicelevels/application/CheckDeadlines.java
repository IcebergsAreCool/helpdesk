package com.example.helpdesk.servicelevels.application;

/** Checks every running clock against its deadlines. Run by a scheduled job every minute. */
public interface CheckDeadlines {

    /** Returns the number of warnings published in this run. */
    int checkAll();
}
