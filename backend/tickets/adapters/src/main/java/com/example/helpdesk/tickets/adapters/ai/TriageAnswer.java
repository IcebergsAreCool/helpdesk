package com.example.helpdesk.tickets.adapters.ai;

/** The model's answer, in fields. Every field may be missing or wrong; the core checks them. */
public record TriageAnswer(String category, String priority, String team, String summary) {}
