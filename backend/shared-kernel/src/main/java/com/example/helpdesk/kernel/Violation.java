package com.example.helpdesk.kernel;

/** A broken business rule, reported for one field of a request. */
public record Violation(String field, String code, String message) {
}
