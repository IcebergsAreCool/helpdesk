package com.example.helpdesk.customers.adapters.dev;

import com.example.helpdesk.customers.application.MaintainCustomers;
import com.example.helpdesk.customers.application.MaintainCustomers.ContractInput;
import com.example.helpdesk.customers.application.MaintainCustomers.TargetsInput;
import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.UserId;
import io.quarkus.arc.profile.IfBuildProfile;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.jboss.logging.Logger;

/**
 * Registers two customers and their contacts when the application starts in
 * development mode, matching the users of the development realm. The other
 * modules receive the contracts through events, as in production.
 */
@IfBuildProfile("dev")
@ApplicationScoped
class DevCustomers {

    private static final Logger LOG = Logger.getLogger(DevCustomers.class);
    private static final Set<String> WORKING_DAYS = Set.of("MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY");

    void seed(@Observes StartupEvent event, MaintainCustomers customers) {
        var actor = new Actor(new UserId("dev-data"), Optional.empty(), Set.of(Permission.MAINTAIN_CONTRACTS),
                Set.of(), Channel.JOB, Optional.empty());
        if (customers.get("acme", actor).isPresent()) {
            return;
        }
        customers.register("acme", "ACME Corporation", contract("PREMIUM", "PT30M", "PT4H"), actor);
        customers.addContact("acme", "contact-acme", "Anna Acme", "contact-acme@example.com", actor);
        customers.register("globex", "Globex", contract("STANDARD", "PT2H", "PT16H"), actor);
        customers.addContact("globex", "contact-globex", "Gustav Globex", "contact-globex@example.com", actor);
        LOG.info("Registered the development customers acme and globex");
    }

    private static ContractInput contract(String level, String criticalResponse, String criticalResolution) {
        return new ContractInput(level, "Europe/Berlin", "08:00", "18:00", WORKING_DAYS, Set.of(), Map.of(
                "CRITICAL", new TargetsInput(criticalResponse, criticalResolution),
                "HIGH", new TargetsInput("PT2H", "PT16H"),
                "NORMAL", new TargetsInput("PT4H", "PT40H"),
                "LOW", new TargetsInput("PT8H", "PT80H")));
    }
}
