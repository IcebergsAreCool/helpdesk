package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.UserId;
import java.time.Instant;

/** An agent's decisions about a suggestion, field by field: the measure of the feature's value. */
public record Review(Decision category, Decision priority, Decision team, UserId by, Instant at) {
}
