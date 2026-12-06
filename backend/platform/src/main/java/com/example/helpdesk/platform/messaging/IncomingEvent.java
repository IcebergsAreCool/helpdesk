package com.example.helpdesk.platform.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * An event as a consumer receives it: the envelope that every event shares,
 * and the rest of the document. Readers pick only the fields they need, and
 * ignore everything else, so that producers can add fields without breaking
 * anyone (a tolerant reader).
 */
public record IncomingEvent(UUID eventId, String type, int version, Instant occurredAt, JsonNode data) {

    public static IncomingEvent parse(ObjectMapper json, String payload) {
        try {
            var node = json.readTree(payload);
            return new IncomingEvent(
                    UUID.fromString(node.required("eventId").asText()),
                    node.required("type").asText(),
                    node.required("version").asInt(),
                    Instant.parse(node.required("occurredAt").asText()),
                    node);
        } catch (JsonProcessingException | RuntimeException e) {
            throw new UnreadableEvent("Not an event of the helpdesk", e);
        }
    }

    public boolean is(String expectedType, int expectedVersion) {
        return type.equals(expectedType) && version == expectedVersion;
    }

    /** A field the event must have; its absence makes the event unreadable. */
    public String text(String field) {
        var value = data.get(field);
        if (value == null || value.isNull()) {
            throw new UnreadableEvent(type + " v" + version + " has no " + field, null);
        }
        return value.asText();
    }

    public Optional<String> optionalText(String field) {
        var value = data.get(field);
        return value == null || value.isNull() ? Optional.empty() : Optional.of(value.asText());
    }

    public UUID uuid(String field) {
        try {
            return UUID.fromString(text(field));
        } catch (IllegalArgumentException e) {
            throw new UnreadableEvent(type + " v" + version + " has no valid " + field, e);
        }
    }

    public Set<String> texts(String field) {
        var values = new LinkedHashSet<String>();
        var array = data.get(field);
        if (array != null && array.isArray()) {
            array.forEach(value -> values.add(value.asText()));
        }
        return values;
    }

    /** A nested object, such as a contract's support hours. */
    public JsonNode node(String field) {
        var value = data.get(field);
        if (value == null || value.isNull()) {
            throw new UnreadableEvent(type + " v" + version + " has no " + field, null);
        }
        return value;
    }
}
