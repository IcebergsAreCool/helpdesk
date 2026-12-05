package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;

public record ContactErased(CustomerId customer, UserId contact, Instant erasedAt) implements CustomerEvent {
}
