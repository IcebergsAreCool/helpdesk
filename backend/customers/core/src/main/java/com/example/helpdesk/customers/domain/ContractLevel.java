package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Arrays;

public enum ContractLevel {
    BASIC, STANDARD, PREMIUM;

    public static ContractLevel parse(String text) {
        return Arrays.stream(values()).filter(level -> level.name().equalsIgnoreCase(text.strip())).findFirst()
                .orElseThrow(() -> new InvalidValue("level.unknown",
                        "The contract level must be one of " + Arrays.toString(values()) + "."));
    }
}
