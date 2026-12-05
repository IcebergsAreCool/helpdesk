package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.UserId;
import java.util.Objects;

/** A person of the customer who may open tickets. Personal data: erased on request. */
public record Contact(UserId user, String name, EmailAddress email) {

    public Contact {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(email, "email");
        name = name.strip();
        if (name.isEmpty() || name.length() > 200) {
            throw new InvalidValue("name.length", "A name has between 1 and 200 characters.");
        }
    }
}
