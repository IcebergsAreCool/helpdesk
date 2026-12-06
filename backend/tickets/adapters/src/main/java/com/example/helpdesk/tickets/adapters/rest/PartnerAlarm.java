package com.example.helpdesk.tickets.adapters.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** An alarm from a partner's monitoring system, in the partner's terms. */
public record PartnerAlarm(
        @NotNull @Pattern(regexp = "critical|major|minor|warning") String severity,
        @NotNull @Size(min = 1, max = 255) String host,
        @NotNull @Size(min = 1, max = 255) String check,
        @NotNull @Size(max = 10_000) String message) {}
