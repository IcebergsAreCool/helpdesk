package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Arrays;

public enum Category {
    NETWORK, HARDWARE, SOFTWARE, ACCOUNT, OUTAGE, OTHER;

    public static Category parse(String text) {
        return Arrays.stream(values())
                .filter(category -> category.name().equalsIgnoreCase(text.strip()))
                .findFirst()
                .orElseThrow(() -> new InvalidValue("category.unknown",
                        "The category must be one of " + Arrays.toString(values()) + "."));
    }
}
