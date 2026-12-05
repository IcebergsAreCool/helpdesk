package com.example.helpdesk.tickets.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CriticalPriorityPolicyTest {

    private final CriticalPriorityPolicy policy = new CriticalPriorityPolicy();

    @ParameterizedTest(name = "{0} for {1} with a {2} contract: allowed = {3}")
    @CsvSource({
            "CRITICAL, OUTAGE,   BASIC,    true",
            "CRITICAL, HARDWARE, PREMIUM,  true",
            "CRITICAL, HARDWARE, STANDARD, false",
            "CRITICAL, NETWORK,  BASIC,    false",
            "HIGH,     HARDWARE, BASIC,    true",
    })
    void critical_priority_is_reserved_for_outages_and_premium_contracts(
            Priority priority, Category category, ContractLevel contract, boolean allowed) {
        assertThat(policy.check(priority, category, contract).isEmpty()).isEqualTo(allowed);
    }
}
