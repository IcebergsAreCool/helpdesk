package com.example.helpdesk.platform.rest;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ETagsTest {

    @Test
    void the_version_travels_as_a_strong_etag() {
        assertThat(ETags.of(3).toString()).isEqualTo("\"3\"");
        assertThat(ETags.version("\"3\"")).isEqualTo(3);
    }

    @ParameterizedTest
    @ValueSource(strings = {"W/\"3\"", "\"three\"", "*", ""})
    void a_value_that_names_no_version_never_matches(String ifMatch) {
        assertThat(ETags.version(ifMatch)).isEqualTo(ETags.NO_VERSION);
    }
}
