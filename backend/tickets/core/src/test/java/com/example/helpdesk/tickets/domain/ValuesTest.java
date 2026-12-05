package com.example.helpdesk.tickets.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.helpdesk.kernel.InvalidValue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.api.Test;

class ValuesTest {

    @ParameterizedTest
    @ValueSource(strings = {"HD-004711", "HD-000001", "HD-999999"})
    void ticket_numbers_have_six_digits(String text) {
        assertThat(new TicketNumber(text).value()).isEqualTo(text);
    }

    @ParameterizedTest
    @ValueSource(strings = {"HD-4711", "hd-004711", "HD-0047110", "../../etc/passwd", ""})
    void anything_else_is_not_a_ticket_number(String text) {
        assertThatThrownBy(() -> new TicketNumber(text)).isInstanceOf(InvalidValue.class);
    }

    @Test
    void a_title_is_stripped_and_has_5_to_200_characters() {
        assertThat(new TicketTitle("  VPN is down  ").value()).isEqualTo("VPN is down");
        assertThatThrownBy(() -> new TicketTitle("VPN")).isInstanceOf(InvalidValue.class)
                .extracting(e -> ((InvalidValue) e).code()).isEqualTo("title.length");
        assertThatThrownBy(() -> new TicketTitle("x".repeat(201))).isInstanceOf(InvalidValue.class);
    }

    @Test
    void categories_and_priorities_are_parsed_regardless_of_case() {
        assertThat(Category.parse(" network ")).isEqualTo(Category.NETWORK);
        assertThat(Priority.parse("Critical")).isEqualTo(Priority.CRITICAL);
        assertThatThrownBy(() -> Category.parse("coffee")).isInstanceOf(InvalidValue.class)
                .extracting(e -> ((InvalidValue) e).code()).isEqualTo("category.unknown");
    }
}
