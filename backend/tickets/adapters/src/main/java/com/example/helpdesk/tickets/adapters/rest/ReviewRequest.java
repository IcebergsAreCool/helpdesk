package com.example.helpdesk.tickets.adapters.rest;

/**
 * What the agent chose: a category and priority (null to ignore that part of
 * the suggestion), and whether the suggested team takes the ticket.
 */
public record ReviewRequest(String category, String priority, boolean teamAccepted) {}
