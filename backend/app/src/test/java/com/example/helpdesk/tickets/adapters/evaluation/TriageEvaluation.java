package com.example.helpdesk.tickets.adapters.evaluation;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.adapters.testing.FakeTriageAssistant;
import com.example.helpdesk.tickets.application.TriageAdvisor;
import com.example.helpdesk.tickets.application.TriageRequest;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.ContractLevel;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketTitle;
import com.example.helpdesk.tickets.domain.TriageCheck;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/**
 * Measures the triage model with the evaluation set (Chapters 08, 19, and 20).
 * Each case goes through the real adapter and {@link TriageCheck}, as in
 * production, so the score is what agents would see. It runs only with the
 * Maven profile {@code evaluation}, against a real model; see
 * {@code code/backend/tickets/adapters/src/evaluation/README.md}.
 */
@QuarkusTest
@TestProfile(TriageEvaluation.RealModel.class)
class TriageEvaluation {

    private static final Path EVALUATION = Path.of("../tickets/adapters/src/evaluation");
    private static final Path REPORT = Path.of("target/evaluation/triage-report.json");
    /** A score may fall by up to two percentage points: models are not fully repeatable. */
    private static final double TOLERANCE = 0.02;

    /** The real model instead of the fake, with the address and the alias from the environment. */
    public static class RealModel implements QuarkusTestProfile {

        @Override
        public Map<String, String> getConfigOverrides() {
            var gateway = System.getenv("AI_GATEWAY_URL");
            if (gateway == null || gateway.isBlank()) {
                throw new IllegalStateException(
                        "Set AI_GATEWAY_URL to the AI gateway of the test environment, or to Ollama's address.");
            }
            var settings = new HashMap<String, String>();
            settings.put("quarkus.arc.exclude-types", FakeTriageAssistant.class.getName());
            model("base-url", gateway + "/v1", settings);
            model("api-key", Objects.requireNonNullElse(System.getenv("AI_GATEWAY_KEY"), "none"), settings);
            model("chat-model.model-name",
                    Objects.requireNonNullElse(System.getenv("TRIAGE_MODEL"), "helpdesk-triage"), settings);
            return settings;
        }

        /** With and without the profile, because the test profile of application.properties sets some of them. */
        private static void model(String key, String value, Map<String, String> settings) {
            settings.put("quarkus.langchain4j.openai." + key, value);
            settings.put("%test.quarkus.langchain4j.openai." + key, value);
        }
    }

    record Case(String id, String title, String description, String contract, List<String> teams, Answer expected) {}

    /** A triage answer; null where there is none, such as a ticket for no team. */
    record Answer(String category, String priority, String team) {}

    record Result(String id, Answer expected, Answer suggested) {}

    private static final Map<String, Function<Answer, String>> FIELDS = Map.of(
            "category", Answer::category,
            "priority", Answer::priority,
            "team", Answer::team);

    @Inject
    TriageAdvisor advisor;

    @Inject
    ObjectMapper json;

    @Test
    void the_scores_do_not_fall_below_the_baseline() throws IOException {
        var check = new TriageCheck(new CriticalPriorityPolicy());
        var results = new ArrayList<Result>();
        for (var c : cases()) {
            var teams = c.teams().stream().map(TeamId::new).toList();
            var proposal = advisor.propose(new TriageRequest(new TicketTitle(c.title()),
                    new Description(c.description()), List.of(Category.values()), teams));
            var suggestion = check.check(proposal, aTicket().build(), ContractLevel.valueOf(c.contract()),
                    Set.copyOf(teams));
            results.add(new Result(c.id(), c.expected(), new Answer(
                    suggestion.category().map(Enum::name).orElse(null),
                    suggestion.priority().map(Enum::name).orElse(null),
                    suggestion.team().map(TeamId::value).orElse(null))));
        }

        var scores = new LinkedHashMap<String, Double>();
        for (var field : List.of("category", "priority", "team")) {
            var get = FIELDS.get(field);
            var matches = results.stream()
                    .filter(result -> Objects.equals(get.apply(result.expected()), get.apply(result.suggested())))
                    .count();
            scores.put(field, (double) matches / results.size());
        }
        Files.createDirectories(REPORT.getParent());
        json.writerWithDefaultPrettyPrinter().writeValue(REPORT.toFile(),
                Map.of("cases", results.size(), "scores", scores, "results", results));

        var baseline = json.readTree(EVALUATION.resolve("baseline.json").toFile());
        var fallen = scores.entrySet().stream()
                .filter(score -> score.getValue() < baseline.path(score.getKey()).asDouble() - TOLERANCE)
                .map(score -> score.getKey() + ": " + score.getValue() + " < " + baseline.path(score.getKey()).asDouble())
                .toList();
        assertThat(fallen)
                .as("Scores below the baseline; the report is %s", REPORT.toAbsolutePath().normalize())
                .isEmpty();
    }

    private List<Case> cases() throws IOException {
        var cases = new ArrayList<Case>();
        for (var line : Files.readAllLines(EVALUATION.resolve("triage-cases.jsonl"))) {
            if (!line.isBlank()) {
                cases.add(json.readValue(line, Case.class));
            }
        }
        return cases;
    }
}
