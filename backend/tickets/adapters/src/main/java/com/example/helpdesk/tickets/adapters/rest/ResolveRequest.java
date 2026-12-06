package com.example.helpdesk.tickets.adapters.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ResolveRequest(@NotNull @Size(max = 50_000) String solution) {}
