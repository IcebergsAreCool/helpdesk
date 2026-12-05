package com.example.helpdesk.kernel;

import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.Set;
import java.util.stream.Collectors;

/** The permissions of the helpdesk, as values for the core. */
public enum Permission {
    CREATE_TICKETS(Permissions.CREATE_TICKETS),
    READ_TICKETS(Permissions.READ_TICKETS),
    COMMENT_ON_TICKETS(Permissions.COMMENT_ON_TICKETS),
    RESOLVE_TICKETS(Permissions.RESOLVE_TICKETS),
    REOPEN_TICKETS(Permissions.REOPEN_TICKETS),
    REASSIGN_TICKETS(Permissions.REASSIGN_TICKETS),
    PRIORITIZE_TICKETS(Permissions.PRIORITIZE_TICKETS),
    REVIEW_SUGGESTIONS(Permissions.REVIEW_SUGGESTIONS),
    MAINTAIN_CONTRACTS(Permissions.MAINTAIN_CONTRACTS),
    MAINTAIN_TEAMS(Permissions.MAINTAIN_TEAMS),
    READ_AUDIT(Permissions.READ_AUDIT);

    private final String roleName;

    Permission(String roleName) {
        this.roleName = roleName;
    }

    public String roleName() {
        return roleName;
    }

    /** The permissions among the roles of a token. Job roles and unknown roles are ignored. */
    public static Set<Permission> fromRoles(Collection<String> roles) {
        var permissions = Arrays.stream(values())
                .filter(permission -> roles.contains(permission.roleName))
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(Permission.class)));
        return Set.copyOf(permissions);
    }
}
