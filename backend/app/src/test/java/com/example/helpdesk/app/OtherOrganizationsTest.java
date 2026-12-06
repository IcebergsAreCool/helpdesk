package com.example.helpdesk.app;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.servicelevels.adapters.testing.TestClocks;
import com.example.helpdesk.tickets.adapters.testing.TestTickets;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaMethod;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.quarkiverse.mcp.server.TextContent;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.test.McpAssured;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.PATCH;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.net.URI;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Chapter 07 asks for a test, for every way in, that tries to reach another
 * organization's ticket. A contact of acme tries it on tickets of globex.
 * The last test fails when a way in that customers can use has no test here.
 */
@QuarkusTest
@TestSecurity(user = "contact-acme", roles = {"ticket:read", "ticket:comment", "ticket:reopen"})
@OidcSecurity(claims = @Claim(key = "organization", value = "acme"))
class OtherOrganizationsTest {

    /** The permissions that customer contacts and partner systems can hold. */
    private static final Set<String> CUSTOMER_PERMISSIONS = Set.of(Permissions.CREATE_TICKETS,
            Permissions.READ_TICKETS, Permissions.COMMENT_ON_TICKETS, Permissions.REOPEN_TICKETS);

    /** Ways in that never address an existing ticket: the organization of a new one comes from the token. */
    private static final Set<String> WITHOUT_AN_EXISTING_TICKET = Set.of(
            "POST /api/tickets", "POST /partner/v1/tickets", "POST /partner/v1/alarms", "tool create_ticket");

    private static final String PNG = "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8/5+hHgAHggJ/PchI7wAAAABJRU5ErkJggg==";

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Covers {
        String[] value();
    }

    @Inject
    TestTickets testTickets;

    @Inject
    TestClocks clocks;

    @TestHTTPResource
    URI baseUri;

    @BeforeEach
    void pointTheMcpClientAtTheApplication() {
        McpAssured.baseUri = baseUri;
    }

    @Test
    @Covers("GET /api/tickets/{number}")
    void the_ticket_cannot_be_read() {
        var number = testTickets.openFor("globex");
        given().get("/api/tickets/{number}", number).then().statusCode(404);
    }

    @Test
    @Covers("POST /api/tickets/{number}/comments")
    void the_ticket_cannot_be_commented() {
        var number = testTickets.openFor("globex");
        given().contentType(JSON).header("X-Requested-With", "JavaScript")
                .body(Map.of("text", "Hello"))
                .post("/api/tickets/{number}/comments", number).then().statusCode(404);
    }

    @Test
    @Covers("GET /api/tickets")
    void the_ticket_does_not_appear_in_lists() {
        var number = testTickets.openFor("globex");
        given().get("/api/tickets?state=open").then().statusCode(200)
                .body("items.number", not(hasItem(number)));
    }

    @Test
    @Covers("POST /api/tickets/{number}/reopen")
    void the_ticket_cannot_be_reopened() {
        var number = testTickets.openFor("globex");
        given().contentType(JSON).header("X-Requested-With", "JavaScript").header("If-Match", "\"0\"")
                .body(Map.of("reason", "Still broken"))
                .post("/api/tickets/{number}/reopen", number).then().statusCode(404);
    }

    @Test
    @Covers("GET /api/tickets/{number}/similar")
    void similar_tickets_are_only_for_staff() {
        var number = testTickets.openFor("globex");
        given().get("/api/tickets/{number}/similar", number).then().statusCode(403);
    }

    @Test
    @Covers("POST /api/tickets/{number}/attachments")
    void no_file_can_be_added() {
        var number = testTickets.openFor("globex");
        given().header("X-Requested-With", "JavaScript")
                .multiPart("file", "screenshot.png", java.util.Base64.getDecoder().decode(PNG), "image/png")
                .post("/api/tickets/{number}/attachments", number).then().statusCode(404);
    }

    @Test
    @Covers("GET /api/tickets/{number}/attachments/{key}")
    void no_file_can_be_downloaded() {
        var number = testTickets.openFor("globex");
        given().redirects().follow(false)
                .get("/api/tickets/{number}/attachments/{key}", number, "any-key").then().statusCode(404);
    }

    @Test
    @Covers("GET /api/service-levels/{ticketId}")
    void the_service_level_cannot_be_read() {
        var number = testTickets.openFor("globex");
        var ticketId = testTickets.idOf(number);
        await().atMost(Duration.ofSeconds(20)).until(() -> clocks.countFor(ticketId) == 1);

        given().get("/api/service-levels/{ticketId}", ticketId).then().statusCode(404);
    }

    @Test
    @Covers("GET /api/teams/{id}/escalations")
    void a_teams_escalations_are_only_for_its_members() {
        given().get("/api/teams/{id}/escalations", "network").then().statusCode(200)
                .body("size()", org.hamcrest.Matchers.is(0));
    }

    @Test
    @TestSecurity(user = "partner-acme-monitoring", roles = {"ticket:read", "ticket:create"})
    @OidcSecurity(claims = {@Claim(key = "organization", value = "acme"),
                            @Claim(key = "azp", value = "partner-acme-monitoring")})
    @Covers("GET /partner/v1/tickets/{number}")
    void a_partner_cannot_read_the_ticket() {
        var number = testTickets.openFor("globex");
        given().get("/partner/v1/tickets/{number}", number).then().statusCode(404);
    }

    @Test
    @Covers("tool get_ticket")
    void the_mcp_tool_does_not_reveal_the_ticket() {
        var number = testTickets.openFor("globex");
        McpAssured.newConnectedStreamableClient()
                .when()
                .toolsCall("get_ticket", Map.of("number", number),
                        response -> assertThat(response.isError()).isTrue())
                .thenAssertResults();
    }

    @Test
    @Covers("tool add_comment")
    void the_mcp_tool_cannot_comment() {
        var number = testTickets.openFor("globex");
        McpAssured.newConnectedStreamableClient()
                .when()
                .toolsCall("add_comment", Map.of("number", number, "text", "Hello"),
                        response -> assertThat(response.isError()).isTrue())
                .thenAssertResults();
    }

    @Test
    @Covers("tool find_tickets")
    void the_mcp_tool_does_not_list_the_ticket() {
        var number = testTickets.openFor("globex");
        McpAssured.newConnectedStreamableClient()
                .when()
                .toolsCall("find_tickets", Map.of("state", "OPEN", "limit", 50), response -> {
                    assertThat(response.isError()).isFalse();
                    assertThat(((TextContent) response.content().getFirst()).text()).doesNotContain(number);
                })
                .thenAssertResults();
    }

    @Test
    void every_way_in_for_customers_has_a_test_here() {
        var covered = Arrays.stream(getClass().getDeclaredMethods())
                .map(method -> method.getAnnotation(Covers.class))
                .filter(java.util.Objects::nonNull)
                .flatMap(covers -> Arrays.stream(covers.value()))
                .collect(Collectors.toCollection(TreeSet::new));
        covered.addAll(WITHOUT_AN_EXISTING_TICKET);

        assertThat(waysInForCustomers()).isSubsetOf(covered);
    }

    // --- Finding the ways in ------------------------------------------------------------

    private static final List<Class<? extends Annotation>> HTTP_METHODS =
            List.of(GET.class, POST.class, PUT.class, DELETE.class, PATCH.class);

    /** Every REST endpoint and MCP tool that a customer contact or partner system may call. */
    private static Set<String> waysInForCustomers() {
        var classes = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
                .importPackages("com.example.helpdesk");
        return classes.stream()
                .flatMap(type -> type.getMethods().stream())
                .filter(OtherOrganizationsTest::customersMayCall)
                .map(OtherOrganizationsTest::describe)
                .flatMap(Optional::stream)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    private static boolean customersMayCall(JavaMethod method) {
        var roles = method.tryGetAnnotationOfType(RolesAllowed.class)
                .or(() -> method.getOwner().tryGetAnnotationOfType(RolesAllowed.class))
                .map(RolesAllowed::value).map(Arrays::asList).orElse(List.of());
        return roles.stream().anyMatch(CUSTOMER_PERMISSIONS::contains);
    }

    private static Optional<String> describe(JavaMethod method) {
        if (method.isAnnotatedWith(Tool.class)) {
            return Optional.of("tool " + method.getAnnotationOfType(Tool.class).name());
        }
        return HTTP_METHODS.stream().filter(method::isAnnotatedWith).findFirst()
                .map(http -> http.getSimpleName() + " " + path(method.getOwner(), method));
    }

    private static String path(JavaClass owner, JavaMethod method) {
        var path = Stream.of(owner.tryGetAnnotationOfType(Path.class), method.tryGetAnnotationOfType(Path.class))
                .flatMap(Optional::stream)
                .map(Path::value)
                .collect(Collectors.joining("/"))
                .replaceAll("\\{(\\w+)\\s*:[^}]*}", "{$1}")
                .replaceAll("/+", "/");
        return path.length() > 1 && path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
    }
}
