package com.example.helpdesk.platform.mcp;

import com.example.helpdesk.kernel.Violation;
import java.util.List;
import java.util.stream.Collectors;

/** Describes the core's violations in plain words, for a model that reads a failed tool result. */
public final class Violations {

    private Violations() {}

    /** For example: "title: The title must have between 5 and 200 characters." */
    public static String describe(List<Violation> violations) {
        return violations.stream()
                .map(violation -> violation.field() + ": " + violation.message())
                .collect(Collectors.joining(" "));
    }
}
