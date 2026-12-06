package com.example.helpdesk.tickets.adapters.testing;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.output.Response;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Replaces the embedding model in tests. Equal texts get equal vectors, and
 * texts that share words get similar ones, which is enough to test the search.
 */
@Alternative
@Priority(1)
@ApplicationScoped
public class FakeEmbeddingModel implements EmbeddingModel {

    public static final int DIMENSIONS = 1024;

    @Override
    public Response<List<Embedding>> embedAll(List<TextSegment> segments) {
        return Response.from(segments.stream().map(segment -> vectorFor(segment.text())).toList());
    }

    @Override
    public int dimension() {
        return DIMENSIONS;
    }

    private static Embedding vectorFor(String text) {
        var vector = new float[DIMENSIONS];
        for (var word : text.toLowerCase(Locale.ROOT).split("\\W+")) {
            if (!word.isEmpty()) {
                var bucket = Math.floorMod(Arrays.hashCode(word.getBytes(StandardCharsets.UTF_8)), DIMENSIONS);
                vector[bucket] += 1;
            }
        }
        vector[0] += 0.001f;   // never the zero vector, which has no direction
        var embedding = Embedding.from(vector);
        embedding.normalize();
        return embedding;
    }
}
