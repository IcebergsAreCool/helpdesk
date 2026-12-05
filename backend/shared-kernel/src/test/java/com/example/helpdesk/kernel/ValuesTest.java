package com.example.helpdesk.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class ValuesTest {

    private record Code(String value) {
        Code {
            if (value.length() != 3) {
                throw new InvalidValue("code.length", "A code has three characters.");
            }
        }
    }

    @Test
    void a_valid_input_becomes_a_value() {
        var violations = new ArrayList<Violation>();

        var code = Values.parse("code", "ABC", Code::new, violations);

        assertThat(code).contains(new Code("ABC"));
        assertThat(violations).isEmpty();
    }

    @Test
    void an_invalid_input_becomes_a_violation_for_its_field() {
        var violations = new ArrayList<Violation>();

        var code = Values.parse("code", "ABCD", Code::new, violations);

        assertThat(code).isEmpty();
        assertThat(violations).containsExactly(
                new Violation("code", "code.length", "A code has three characters."));
    }

    @Test
    void a_missing_input_becomes_a_violation_too() {
        var violations = new ArrayList<Violation>();

        Values.parse("code", null, Code::new, violations);
        Values.parse("code", "  ", Code::new, violations);

        assertThat(violations).extracting(Violation::code).containsExactly("code.missing", "code.missing");
    }
}
