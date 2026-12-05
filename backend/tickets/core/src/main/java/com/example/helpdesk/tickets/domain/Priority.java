package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Arrays;

/** Low, normal, high, or critical, in that order. */
public enum Priority {
    LOW, NORMAL, HIGH, CRITICAL;

    public static Priority parse(String text) {
        return Arrays.stream(values())
                .filter(priority -> priority.name().equalsIgnoreCase(text.strip()))
                .findFirst()
                .orElseThrow(() -> new InvalidValue("priority.unknown",
                        "The priority must be one of " + Arrays.toString(values()) + "."));
    }
}
