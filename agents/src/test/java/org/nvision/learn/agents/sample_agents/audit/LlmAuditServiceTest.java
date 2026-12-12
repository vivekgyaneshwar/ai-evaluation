package org.nvision.learn.agents.sample_agents.audit;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.slf4j.MDC;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class LlmAuditServiceTest {

    @TempDir
    Path temporaryDirectory;

    @AfterEach
    void clearCorrelationId() {
        MDC.remove(LlmAuditService.CORRELATION_ID_MDC_KEY);
    }

    @Test
    void appendsResponsesUnderOneCorrelationIdWithoutPromptContent() throws Exception {
        String correlationId = "e9c2c983-4144-49eb-b0a2-f08ccba329d8";
        MDC.put(LlmAuditService.CORRELATION_ID_MDC_KEY, correlationId);
        Path auditFile = temporaryDirectory.resolve("audit.jsonl");
        LlmAuditService auditService = new LlmAuditService(new ObjectMapper(), auditFile.toString());

        auditService.record(
                auditService.currentCorrelationId(),
                "rag_answer",
                "general",
                "gemini-4-hydrogen",
                "success",
                42,
                "An audited answer",
                "The user question",
                java.util.List.of("Retrieved passage"),
                Map.of("category", "general"),
                null);
        auditService.record(
                auditService.currentCorrelationId(),
                "adk_model_response",
                "core_agent",
                "gemini-4-hydrogen",
                "success",
                14,
                "A correlated delegate response",
                "The user question",
                java.util.List.of("Delegate tool result"),
                Map.of("finalResponse", false),
                null);

        String[] lines = Files.readString(auditFile).strip().split("\\R");
        JsonNode firstRecord = new ObjectMapper().readTree(lines[0]);
        JsonNode secondRecord = new ObjectMapper().readTree(lines[1]);
        assertEquals(2, lines.length);
        assertEquals(correlationId, firstRecord.path("correlationId").asText());
        assertEquals(correlationId, secondRecord.path("correlationId").asText());
        assertEquals("An audited answer", firstRecord.path("responseText").asText());
        assertEquals("The user question", firstRecord.path("prompt").asText());
        assertEquals("Retrieved passage", firstRecord.path("context").get(0).asText());
        assertEquals("gemini-4-hydrogen", firstRecord.path("model").asText());
        assertFalse(firstRecord.path("context").isEmpty());
    }
}
