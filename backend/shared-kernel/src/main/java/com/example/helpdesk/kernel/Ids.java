package com.example.helpdesk.kernel;

import java.util.Objects;

/** The common check of the identifiers that wrap a text. */
final class Ids {

    private Ids() {}

    static String check(String value, String what) {
        Objects.requireNonNull(value, what);
        if (value.isBlank() || value.length() > 200) {
            throw new InvalidValue("id.invalid", "Not a valid " + what + ": '" + value + "'.");
        }
        return value;
    }
}
