package com.example.helpdesk.tickets.adapters.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ReopenRequest(@NotNull @Size(max = 5_000) String reason) {}
