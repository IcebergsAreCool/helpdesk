package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Objects;
import java.util.regex.Pattern;

public record EmailAddress(String value) {

    private static final Pattern FORMAT = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");

    public EmailAddress {
        Objects.requireNonNull(value, "value");
        value = value.strip();
        if (value.length() > 254 || !FORMAT.matcher(value).matches()) {
            throw new InvalidValue("email.format", "Not a valid email address.");
        }
    }
}
