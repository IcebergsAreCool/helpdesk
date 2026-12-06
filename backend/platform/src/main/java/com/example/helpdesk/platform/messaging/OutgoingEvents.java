package com.example.helpdesk.platform.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.time.Instant;
import java.util.UUID;

/**
 * Writes an event in the helpdesk's format: the envelope first, then the
 * fields of the message record.
 */
public final class OutgoingEvents {

    private final ObjectMapper json;

    public OutgoingEvents(ObjectMapper json) {
        this.json = json;
    }

    public OutboxEntry entry(String topic, String key, String type, int version, Instant occurredAt, Object data) {
        var eventId = UUID.randomUUID();
        ObjectNode node = json.createObjectNode();
        node.put("eventId", eventId.toString());
        node.put("type", type);
        node.put("version", version);
        node.put("occurredAt", occurredAt.toString());
        node.setAll((ObjectNode) json.valueToTree(data));
        return OutboxEntry.of(eventId, topic, key, node.toString(), occurredAt);
    }
}
