package com.example.helpdesk.tickets.adapters.ai;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.platform.observability.ErrorCodes;
import com.example.helpdesk.tickets.application.TriageAdvisor;
import com.example.helpdesk.tickets.application.TriageRequest;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.TriageProposal;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.stream.Collectors;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.jboss.logging.Logger;

/**
 * Asks the triage model through the company's AI gateway. A slow or failing
 * model never reaches the rest of the application: after twenty seconds, or
 * on any error, the answer is an empty proposal.
 */
@ApplicationScoped
class LangChainTriageAdvisor implements TriageAdvisor {

    private static final Logger LOG = Logger.getLogger(LangChainTriageAdvisor.class);

    private final TriageAssistant assistant;
    private final MeterRegistry registry;

    LangChainTriageAdvisor(TriageAssistant assistant, MeterRegistry registry) {
        this.assistant = assistant;
        this.registry = registry;
    }

    @Override
    @Timeout(value = 20, unit = ChronoUnit.SECONDS)
    @Fallback(fallbackMethod = "noProposal")
    public TriageProposal propose(TriageRequest request) {
        var answer = assistant.triage(request.title().value(), request.description().value(),
                categories(request.categories()), teams(request.teams()));
        if (answer == null) {
            return TriageProposal.none();
        }
        return new TriageProposal(answer.category(), answer.priority(), answer.team(), answer.summary());
    }

    TriageProposal noProposal(TriageRequest request, Throwable failure) {
        // never the request: it contains the customer's text
        ErrorCodes.warn(LOG, ErrorCodes.MODEL_FAILED, null, "The triage model gave no answer: %s",
                failure.getClass().getSimpleName());
        registry.counter("helpdesk.ai.failures", "feature", "triage").increment();
        return TriageProposal.none();
    }

    private static String categories(List<Category> categories) {
        return categories.stream().map(Enum::name).collect(Collectors.joining(", "));
    }

    private static String teams(List<TeamId> teams) {
        return teams.isEmpty() ? "(none)" : teams.stream().map(TeamId::value).collect(Collectors.joining(", "));
    }
}
