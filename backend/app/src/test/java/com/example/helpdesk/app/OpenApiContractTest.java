package com.example.helpdesk.app;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;

import io.quarkus.test.junit.QuarkusTest;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

/**
 * Compares the API description that Quarkus generates with the reviewed one
 * in {@code code/api/helpdesk-api.yaml} (Chapters 15 and 20).
 */
@QuarkusTest
class OpenApiContractTest {

    private static final Path COMMITTED = Path.of("../../api/helpdesk-api.yaml");
    private static final Path GENERATED = Path.of("target/openapi/helpdesk-api.yaml");

    @Test
    void the_generated_description_matches_the_committed_one() throws IOException {
        var generated = given().accept("application/yaml").get("/q/openapi")
                .then().statusCode(200).extract().asString();
        Files.createDirectories(GENERATED.getParent());
        Files.writeString(GENERATED, generated);

        var committed = Files.exists(COMMITTED) ? Files.readString(COMMITTED) : "";

        assertThat(normalized(generated))
                .as("The REST API changed. Review %s and copy it to code/api/helpdesk-api.yaml "
                        + "in the same pull request as the change.", GENERATED.toAbsolutePath().normalize())
                .isEqualTo(normalized(committed));
    }

    private static String normalized(String text) {
        return text.replace("\r\n", "\n").strip();
    }
}
