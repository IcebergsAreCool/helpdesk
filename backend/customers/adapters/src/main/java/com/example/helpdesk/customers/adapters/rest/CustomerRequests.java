package com.example.helpdesk.customers.adapters.rest;

import com.example.helpdesk.customers.application.MaintainCustomers.ContractInput;
import com.example.helpdesk.customers.application.MaintainCustomers.TargetsInput;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** The requests of the customers API. Only format limits here; the core checks the rules. */
public final class CustomerRequests {

    private CustomerRequests() {}

    public record RegisterCustomerRequest(@NotNull @Size(max = 200) String id,
                                          @NotNull @Size(max = 500) String name,
                                          @Valid @NotNull ContractRequest contract) {}

    /**
     * A contract: the level, the support hours in the customer's time zone,
     * and the response and resolution targets per priority, as ISO-8601
     * durations such as {@code PT4H}.
     */
    public record ContractRequest(@NotNull String level,
                                  @NotNull String zone,
                                  @NotNull String opens,
                                  @NotNull String closes,
                                  @NotNull @Size(max = 7) Set<String> workingDays,
                                  @NotNull @Size(max = 400) Set<String> holidays,
                                  @NotNull @Size(max = 10) Map<String, @Valid @NotNull TargetsRequest> targets) {

        ContractInput toInput() {
            var inputs = new TreeMap<String, TargetsInput>();
            targets.forEach((priority, t) -> inputs.put(priority, new TargetsInput(t.response(), t.resolution())));
            return new ContractInput(level, zone, opens, closes, workingDays, holidays, inputs);
        }
    }

    public record TargetsRequest(@NotNull String response, @NotNull String resolution) {}

    public record ContactRequest(@NotNull @Size(max = 200) String user,
                                 @NotNull @Size(max = 500) String name,
                                 @NotNull @Size(max = 320) String email) {}
}
