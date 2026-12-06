package com.example.helpdesk.platform.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class LoginResourceTest {

    @ParameterizedTest
    @ValueSource(strings = {"/tickets/HD-004711", "/tickets?state=NEW", "/"})
    void returns_to_a_page_of_the_application(String returnTo) {
        assertThat(LoginResource.safePath(returnTo)).isEqualTo(returnTo);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"https://evil.example", "//evil.example", "/\\evil.example", "tickets", "/x\r\nLocation: y"})
    void never_sends_the_user_to_another_site(String returnTo) {
        assertThat(LoginResource.safePath(returnTo)).isEqualTo("/");
    }
}
