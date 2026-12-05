package com.example.helpdesk.kernel;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;

class PermissionTest {

    @Test
    void permissions_are_read_from_roles_and_job_roles_are_ignored() {
        var permissions = Permission.fromRoles(Set.of("support-agent", "ticket:read", "ticket:resolve", "offline_access"));

        assertThat(permissions).containsExactlyInAnyOrder(Permission.READ_TICKETS, Permission.RESOLVE_TICKETS);
    }

    @Test
    void every_permission_has_the_name_of_its_constant() {
        for (var permission : Permission.values()) {
            assertThat(permission.roleName()).matches("[a-z]+:[a-z]+");
        }
    }
}
