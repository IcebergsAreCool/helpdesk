package com.example.helpdesk.tickets.adapters.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** {@code internal}: only staff see it. {@code waitForCustomer}: the agent asks a question and waits. */
public record CommentRequest(@NotNull @Size(max = 50_000) String text, boolean internal, boolean waitForCustomer) {}
