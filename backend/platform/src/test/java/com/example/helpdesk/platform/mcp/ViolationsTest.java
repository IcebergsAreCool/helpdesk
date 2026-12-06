package com.example.helpdesk.platform.mcp;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.Violation;
import java.util.List;
import org.junit.jupiter.api.Test;

class ViolationsTest {

    @Test
    void describes_each_violation_with_its_field() {
        var violations = List.of(
                new Violation("title", "title.length", "The title must have between 5 and 200 characters."),
                new Violation("category", "category.unknown", "The category is unknown."));

        assertThat(Violations.describe(violations)).isEqualTo(
                "title: The title must have between 5 and 200 characters. category: The category is unknown.");
    }
}
