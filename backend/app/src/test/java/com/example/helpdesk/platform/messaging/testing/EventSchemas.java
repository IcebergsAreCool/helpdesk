package com.example.helpdesk.platform.messaging.testing;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SchemaValidatorsConfig;
import com.networknt.schema.SpecVersion;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Validates an event's message against the schema that the module publishes
 * for it: {@code /events/ticket-created-v1.schema.json} for TicketCreated.
 * Formats such as uuid and date-time are checked, too.
 */
public final class EventSchemas {

    private static final Pattern WORD_START = Pattern.compile("(?<=[a-z])(?=[A-Z])");

    private EventSchemas() {}

    /** The schema's complaints about the payload; empty if it is valid. */
    public static List<String> violations(ObjectMapper json, Object event, String payload) throws IOException {
        var name = WORD_START.matcher(event.getClass().getSimpleName()).replaceAll("-").toLowerCase(Locale.ROOT);
        var resource = "/events/" + name + "-v1.schema.json";
        try (var schemaFile = EventSchemas.class.getResourceAsStream(resource)) {
            if (schemaFile == null) {
                return List.of("There is no schema " + resource);
            }
            var schema = JsonSchemaFactory.getInstance(SpecVersion.VersionFlag.V202012).getSchema(schemaFile,
                    SchemaValidatorsConfig.builder().formatAssertionsEnabled(true).build());
            return schema.validate(json.readTree(payload)).stream().map(Object::toString).toList();
        }
    }
}
