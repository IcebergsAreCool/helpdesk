package com.example.helpdesk.platform.rest;

import io.quarkus.smallrye.openapi.OpenApiFilter;
import java.util.List;
import org.eclipse.microprofile.openapi.OASFactory;
import org.eclipse.microprofile.openapi.OASFilter;
import org.eclipse.microprofile.openapi.models.OpenAPI;
import org.eclipse.microprofile.openapi.models.Operation;
import org.eclipse.microprofile.openapi.models.media.Content;
import org.eclipse.microprofile.openapi.models.media.Schema;
import org.eclipse.microprofile.openapi.models.media.Schema.SchemaType;

/**
 * Describes the Problem Details of every error response in the API
 * description, so that the frontend and partners can generate types for
 * errors as well as for answers (Chapter 15). The resources only return
 * problems through {@link Problems}, so one description fits all of them.
 */
@OpenApiFilter(OpenApiFilter.RunStage.BUILD)
public class ProblemResponses implements OASFilter {

    @Override
    public void filterOpenAPI(OpenAPI openAPI) {
        openAPI.getComponents()
                .addSchema("Violation", violation())
                .addSchema("Problem", problem());
        if (openAPI.getPaths() == null || openAPI.getPaths().getPathItems() == null) {
            return;
        }
        openAPI.getPaths().getPathItems().values().forEach(item ->
                item.getOperations().values().forEach(ProblemResponses::describeProblems));
    }

    private static void describeProblems(Operation operation) {
        var responses = operation.getResponses();
        if (responses.getAPIResponses() != null) {
            responses.getAPIResponses().forEach((status, response) -> {
                // A 401 starts the login and has no body of its own.
                if ((status.startsWith("4") || status.startsWith("5")) && !status.equals("401")
                        && response.getContent() == null) {
                    response.setContent(problemContent());
                }
            });
        }
        if (!responses.hasAPIResponse("default")) {
            responses.addAPIResponse("default", OASFactory.createAPIResponse()
                    .description("A problem, described as RFC 9457 Problem Details")
                    .content(problemContent()));
        }
    }

    private static Content problemContent() {
        return OASFactory.createContent().addMediaType(Problems.MEDIA_TYPE,
                OASFactory.createMediaType().schema(OASFactory.createSchema().ref("Problem")));
    }

    private static Schema problem() {
        return OASFactory.createSchema()
                .addType(SchemaType.OBJECT)
                .description("RFC 9457 Problem Details. Further members depend on the type.")
                .addProperty("type", text("A URI that names the kind of problem; clients decide by it"))
                .addProperty("title", text("A short summary of the kind of problem"))
                .addProperty("status", OASFactory.createSchema().addType(SchemaType.INTEGER).format("int32"))
                .addProperty("detail", text("What happened in this case, for people"))
                .addProperty("violations", OASFactory.createSchema().addType(SchemaType.ARRAY)
                        .items(OASFactory.createSchema().ref("Violation")))
                .addProperty("traceId", text("The trace of the request, for the helpdesk's support"))
                .required(List.of("type", "title", "status"));
    }

    private static Schema violation() {
        return OASFactory.createSchema()
                .addType(SchemaType.OBJECT)
                .description("One field that broke a rule. The frontend shows a text for each code.")
                .addProperty("field", text("The field, as named in the request"))
                .addProperty("code", text("A stable code, such as title.length"))
                .addProperty("message", text("An English explanation, for developers"))
                .required(List.of("field", "code", "message"));
    }

    private static Schema text(String description) {
        return OASFactory.createSchema().addType(SchemaType.STRING).description(description);
    }
}
