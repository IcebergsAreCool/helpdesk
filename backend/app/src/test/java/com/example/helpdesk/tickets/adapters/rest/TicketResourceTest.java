package com.example.helpdesk.tickets.adapters.rest;

import static io.restassured.RestAssured.given;
import static io.restassured.http.ContentType.JSON;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;

import com.example.helpdesk.tickets.adapters.testing.TestMemberships;
import com.example.helpdesk.tickets.adapters.testing.TestTickets;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import jakarta.inject.Inject;
import java.util.Map;
import org.junit.jupiter.api.Test;

@QuarkusTest
class TicketResourceTest {

    private static final String JAVASCRIPT = "JavaScript";

    @Inject
    TestTickets testTickets;

    @Inject
    TestMemberships memberships;

    @Test
    @TestSecurity(user = "contact-acme", roles = {"ticket:create", "ticket:read"})
    @OidcSecurity(claims = @Claim(key = "organization", value = "acme"))
    void a_contact_opens_a_ticket_and_finds_it_in_the_list() {
        var created = given().contentType(JSON).header("X-Requested-With", JAVASCRIPT)
                .body(Map.of("title", "Printer jams", "description", "The printer on floor 3 jams on every page.",
                        "category", "HARDWARE", "priority", "NORMAL"))
                .when().post("/api/tickets")
                .then().statusCode(201)
                .extract();
        String number = created.path("number");
        assertThat(created.header("Location")).endsWith("/api/tickets/" + number);

        given().get("/api/tickets?state=open").then().statusCode(200)
                .body("items.number", hasItem(number));
    }

    @Test
    @TestSecurity(user = "contact-acme", roles = {"ticket:create"})
    @OidcSecurity(claims = @Claim(key = "organization", value = "acme"))
    void a_ticket_without_a_title_is_refused_with_the_field_named() {
        given().contentType(JSON).header("X-Requested-With", JAVASCRIPT)
                .body(Map.of("description", "Something", "category", "HARDWARE", "priority", "NORMAL"))
                .when().post("/api/tickets")
                .then().statusCode(400)
                .contentType("application/problem+json")
                .body("violations[0].field", equalTo("title"));
    }

    @Test
    @TestSecurity(user = "agent-0815", roles = {"ticket:read", "ticket:resolve"})
    void resolving_with_an_outdated_version_is_refused() {
        var number = testTickets.assignedTo("network", "agent-0815");
        memberships.add("agent-0815", "network");
        var version = given().get("/api/tickets/{number}", number).then().statusCode(200)
                .extract().header("ETag");
        testTickets.addCommentAsCustomer(number, "Any news?");

        given().contentType(JSON)
                .header("X-Requested-With", JAVASCRIPT)
                .header("If-Match", version)
                .body(Map.of("solution", "Restarted the router."))
                .when().post("/api/tickets/{number}/resolve", number)
                .then().statusCode(412)
                .contentType("application/problem+json")
                .body("type", endsWith("/changed-in-the-meantime"));
    }

    @Test
    @TestSecurity(user = "agent-0815", roles = {"ticket:read", "ticket:resolve"})
    void resolving_with_the_current_version_works() {
        var number = testTickets.assignedTo("network", "agent-0815");
        memberships.add("agent-0815", "network");
        var version = given().get("/api/tickets/{number}", number).then().statusCode(200)
                .extract().header("ETag");

        given().contentType(JSON)
                .header("X-Requested-With", JAVASCRIPT)
                .header("If-Match", version)
                .body(Map.of("solution", "Restarted the router."))
                .when().post("/api/tickets/{number}/resolve", number)
                .then().statusCode(204)
                .header("ETag", not(equalTo(version)));

        given().get("/api/tickets/{number}", number).then().statusCode(200)
                .body("status", equalTo("RESOLVED"))
                .body("solution", equalTo("Restarted the router."));
    }

    @Test
    @TestSecurity(user = "agent-0815", roles = {"ticket:read", "ticket:resolve"})
    void resolving_without_a_version_is_refused() {
        var number = testTickets.assignedTo("network", "agent-0815");
        memberships.add("agent-0815", "network");

        given().contentType(JSON)
                .header("X-Requested-With", JAVASCRIPT)
                .body(Map.of("solution", "Restarted the router."))
                .when().post("/api/tickets/{number}/resolve", number)
                .then().statusCode(428);
    }

    @Test
    @TestSecurity(user = "contact-acme", roles = {"ticket:create"})
    @OidcSecurity(claims = @Claim(key = "organization", value = "acme"))
    void a_change_without_the_header_of_the_web_app_is_refused() {
        given().contentType(JSON)
                .cookie("q_session", "anything")
                .body(Map.of("title", "Printer jams", "description", "It jams.",
                        "category", "HARDWARE", "priority", "NORMAL"))
                .when().post("/api/tickets")
                .then().statusCode(403);
    }

    @Test
    @TestSecurity(user = "contact-acme", roles = {"ticket:read"})
    @OidcSecurity(claims = @Claim(key = "organization", value = "acme"))
    void a_caller_without_the_permission_receives_a_problem() {
        given().contentType(JSON)
                .header("X-Requested-With", JAVASCRIPT)
                .header("If-Match", "\"0\"")
                .body(Map.of("solution", "Restarted the router."))
                .when().post("/api/tickets/{number}/resolve", "HD-000001")
                .then().statusCode(403)
                .contentType("application/problem+json")
                .body("type", endsWith("/not-allowed"));
    }

    @Test
    void an_anonymous_caller_is_refused() {
        given().get("/api/tickets").then().statusCode(401);
    }
}
