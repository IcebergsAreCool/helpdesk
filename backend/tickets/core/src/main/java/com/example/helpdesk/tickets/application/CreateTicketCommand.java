package com.example.helpdesk.tickets.application;

/** The input as the caller sent it. Turning it into values is the use case's job. */
public record CreateTicketCommand(String title, String description,
                                  String category, String priority) {}
