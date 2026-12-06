package com.example.helpdesk.teams.adapters.rest;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class TeamRequests {

    private TeamRequests() {}

    public record SaveTeamRequest(@NotNull @Size(max = 500) String name,
                                  @NotNull @Size(max = 50) Set<String> skills,
                                  @NotNull @Size(max = 500) Set<String> members,
                                  @NotNull @Size(max = 5_000) Set<String> customers) {}

    /** Without an agent, the team's least busy member takes the ticket. */
    public record ReassignRequest(@NotNull String team, String agent) {}
}
