package org.nvision.learn.agents.sample_agents.audit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LlmAuditService {

    public static final String CORRELATION_ID_MDC_KEY = "llmCorrelationId";

    private final ObjectMapper objectMapper;
    private final Path auditFile;
    private final Object writeLock = new Object();

    public LlmAuditService(
            ObjectMapper objectMapper,
            @Value("${llm.audit.file:./logs/llm-audit.jsonl}") String auditFile) {
        this.objectMapper = objectMapper;
        this.auditFile = Path.of(auditFile).toAbsolutePath().normalize();
    }

    public String currentCorrelationId() {
        String correlationId = MDC.get(CORRELATION_ID_MDC_KEY);
        return correlationId == null || correlationId.isBlank()
                ? UUID.randomUUID().toString()
                : correlationId;
    }

    public void record(
            String correlationId,
            String operation,
            String actor,
            String model,
            String status,
            long durationMs,
            String responseText,
            String prompt,
            List<String> context,
            Map<String, Object> metadata,
            String errorType) {
        String resolvedCorrelationId = correlationId == null || correlationId.isBlank()
                ? currentCorrelationId()
                : correlationId;
        AuditRecord record = new AuditRecord(
                Instant.now().toString(),
                resolvedCorrelationId,
                UUID.randomUUID().toString(),
                operation,
                actor,
                model,
                status,
                durationMs,
                responseText,
                prompt,
                List.copyOf(context),
                Map.copyOf(metadata),
                errorType);

        synchronized (writeLock) {
            try {
                Files.createDirectories(auditFile.getParent());
                Files.writeString(
                        auditFile,
                        objectMapper.writeValueAsString(record) + System.lineSeparator(),
                        StandardCharsets.UTF_8,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.WRITE,
                        StandardOpenOption.APPEND);
            } catch (IOException e) {
                throw new IllegalStateException("Unable to write LLM audit record to " + auditFile, e);
            }
        }
    }

    private record AuditRecord(
            String timestamp,
            String correlationId,
            String callId,
            String operation,
            String actor,
            String model,
            String status,
            long durationMs,
            String responseText,
            String prompt,
            List<String> context,
            Map<String, Object> metadata,
            String errorType) {
    }
}
