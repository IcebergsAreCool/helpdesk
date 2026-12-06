package com.example.helpdesk.app;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Development must never run with permissions that production does not
 * have: the client roles of the development realm must be exactly the ones
 * that Terraform creates in Keycloak (Chapter 17).
 */
class RealmRolesTest {

    private static final Path REALM = Path.of("src/test/resources/helpdesk-realm.json");
    private static final Path TERRAFORM = Path.of("../../deploy/terraform/keycloak");

    private static final String BLOCK = "(?s)\\b%s\\s*=\\s*\\{(.*?)\\n\\s*}";
    private static final Pattern PERMISSION = Pattern.compile("\"([^\"]+)\"\\s*=\\s*\"[^\"]*\"");
    private static final Pattern JOB_ROLE = Pattern.compile("\"([^\"]+)\"\\s*=\\s*\\[([^]]*)]");
    private static final Pattern TEAM_LEAD = Pattern.compile(
            "(?s)resource\\s+\"keycloak_role\"\\s+\"team_lead\"\\s*\\{.*?composite_roles\\s*=\\s*\\[(.*?)\\n\\s*]");
    private static final Pattern REFERENCE = Pattern.compile("keycloak_role\\.(?:job|permission)\\[\"([^\"]+)\"]");
    private static final Pattern QUOTED = Pattern.compile("\"([^\"]+)\"");

    @Test
    void the_realm_has_exactly_the_roles_that_terraform_creates() throws IOException {
        assertThat(realmRoles()).isEqualTo(terraformRoles());
    }

    /** Each client role of the helpdesk client, with the roles it contains. */
    private static Map<String, Set<String>> realmRoles() throws IOException {
        var realm = new ObjectMapper().readTree(REALM.toFile());
        var roles = new TreeMap<String, Set<String>>();
        for (JsonNode role : realm.path("roles").path("client").path("helpdesk")) {
            var composites = new TreeSet<String>();
            role.path("composites").path("client").path("helpdesk").forEach(name -> composites.add(name.asText()));
            roles.put(role.path("name").asText(), composites);
        }
        return roles;
    }

    private static Map<String, Set<String>> terraformRoles() throws IOException {
        String hcl;
        try (Stream<Path> files = Files.list(TERRAFORM)) {
            hcl = files.filter(file -> file.toString().endsWith(".tf")).sorted()
                    .map(RealmRolesTest::read).collect(Collectors.joining("\n"));
        }
        var roles = new TreeMap<String, Set<String>>();
        PERMISSION.matcher(block(hcl, "permissions")).results()
                .forEach(match -> roles.put(match.group(1), new TreeSet<>()));
        JOB_ROLE.matcher(block(hcl, "job_roles")).results()
                .forEach(match -> roles.put(match.group(1), names(QUOTED, match.group(2))));
        var teamLead = TEAM_LEAD.matcher(hcl);
        assertThat(teamLead.find()).as("the team lead role in Terraform").isTrue();
        roles.put("team-lead", names(REFERENCE, teamLead.group(1)));
        return roles;
    }

    private static String block(String hcl, String name) {
        var matcher = Pattern.compile(BLOCK.formatted(name)).matcher(hcl);
        assertThat(matcher.find()).as("the block %s in Terraform", name).isTrue();
        return matcher.group(1);
    }

    private static Set<String> names(Pattern pattern, String text) {
        return pattern.matcher(text).results().map(match -> match.group(1))
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static String read(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
