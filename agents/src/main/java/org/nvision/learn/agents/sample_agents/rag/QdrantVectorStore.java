package org.nvision.learn.agents.sample_agents.rag;

import com.fasterxml.jackson.databind.JsonNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class QdrantVectorStore {

    private static final Logger log = LoggerFactory.getLogger(QdrantVectorStore.class);

    private final RestClient restClient;
    private final String collection;
    private final int vectorDimensions;
    private volatile boolean collectionReady;

    public QdrantVectorStore(
            @Value("${rag.qdrant.url:http://localhost:6333}") String qdrantUrl,
            @Value("${rag.qdrant.collection:agent_documents}") String collection,
            @Value("${rag.qdrant.api-key:}") String apiKey,
            @Value("${rag.embedding.dimensions:768}") int vectorDimensions) {
        RestClient.Builder builder = RestClient.builder().baseUrl(qdrantUrl);
        if (!apiKey.isBlank()) {
            builder.defaultHeader("api-key", apiKey);
        }
        this.restClient = builder.build();
        this.collection = collection;
        this.vectorDimensions = vectorDimensions;
    }

    public void ensureCollection() {
        if (collectionReady) {
            return;
        }
        synchronized (this) {
            if (collectionReady) {
                return;
            }
            boolean created = false;
            try {
                JsonNode response = restClient.get()
                        .uri("/collections/{collection}", collection)
                        .retrieve()
                        .body(JsonNode.class);
                int existingDimensions = response == null
                        ? -1
                        : response.path("result").path("config").path("params")
                                .path("vectors").path("size").asInt(-1);
                if (existingDimensions != vectorDimensions) {
                    throw new IllegalStateException("Qdrant collection " + collection
                            + " has vector size " + existingDimensions
                            + "; expected " + vectorDimensions);
                }
            } catch (HttpClientErrorException.NotFound e) {
                restClient.put()
                        .uri("/collections/{collection}", collection)
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("vectors", Map.of(
                                "size", vectorDimensions,
                                "distance", "Cosine")))
                        .retrieve()
                        .toBodilessEntity();
                created = true;
            }
            collectionReady = true;
            if (created) {
                log.info("Created Qdrant collection={} vectorDimensions={}", collection, vectorDimensions);
            } else {
                log.debug("Validated Qdrant collection={} vectorDimensions={}", collection, vectorDimensions);
            }
        }
    }

    public void replaceSource(String source, String category, List<String> chunks, List<List<Float>> vectors) {
        if (chunks.size() != vectors.size()) {
            throw new IllegalArgumentException("Each document chunk must have one embedding");
        }
        ensureCollection();
        deleteSource(source);

        List<Map<String, Object>> points = new ArrayList<>(chunks.size());
        for (int i = 0; i < chunks.size(); i++) {
            String id = UUID.nameUUIDFromBytes((source + ":" + i).getBytes(StandardCharsets.UTF_8)).toString();
            points.add(Map.of(
                    "id", id,
                    "vector", vectors.get(i),
                    "payload", Map.of(
                            "source", source,
                            "category", category,
                            "text", chunks.get(i),
                            "chunk", i)));
        }

        restClient.put()
                .uri("/collections/{collection}/points?wait=true", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("points", points))
                .retrieve()
                .toBodilessEntity();
        log.info("Replaced Qdrant source={} category={} chunks={}", source, category, chunks.size());
    }

    public List<RetrievedChunk> search(List<Float> vector, int limit) {
        return search(vector, limit, null);
    }

    public List<RetrievedChunk> search(List<Float> vector, int limit, String category) {
        ensureCollection();
        log.debug("Searching Qdrant collection={} limit={} category={}", collection, limit, category);
        JsonNode response = restClient.post()
                .uri("/collections/{collection}/points/query", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(buildQueryRequest(vector, limit, category))
                .retrieve()
                .body(JsonNode.class);
        JsonNode points = response == null ? null : response.path("result").path("points");
        if (points == null || !points.isArray()) {
            throw new IllegalStateException("Qdrant returned an invalid point-query response");
        }

        List<RetrievedChunk> results = new ArrayList<>(points.size());
        for (JsonNode point : points) {
            JsonNode payload = point.path("payload");
            if (!payload.hasNonNull("source") || !payload.hasNonNull("text")) {
                throw new IllegalStateException("Qdrant returned a point without source or text payload");
            }
            results.add(new RetrievedChunk(payload.get("source").asText(), payload.get("text").asText()));
        }
        log.debug("Qdrant search returned {} chunk(s)", results.size());
        return List.copyOf(results);
    }

    static Map<String, Object> buildQueryRequest(List<Float> vector, int limit, String category) {
        Map<String, Object> query = new HashMap<>();
        query.put("query", vector);
        query.put("limit", limit);
        query.put("with_payload", true);
        if (category != null) {
            query.put("filter", Map.of("must", List.of(Map.of(
                    "key", "category",
                    "match", Map.of("value", category)))));
        }
        return query;
    }

    private void deleteSource(String source) {
        Map<String, Object> sourceCondition = Map.of(
                "key", "source",
                "match", Map.of("value", source));
        Map<String, Object> filter = Map.of("must", List.of(sourceCondition));
        restClient.post()
                .uri("/collections/{collection}/points/delete?wait=true", collection)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("filter", filter))
                .retrieve()
                .toBodilessEntity();
    }

    public record RetrievedChunk(String source, String text) {
    }
}
