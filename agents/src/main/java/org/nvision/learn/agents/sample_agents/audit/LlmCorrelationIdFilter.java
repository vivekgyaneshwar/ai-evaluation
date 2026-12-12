package org.nvision.learn.agents.sample_agents.audit;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.UUID;

@Component
public class LlmCorrelationIdFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Correlation-ID";

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        String previousCorrelationId = MDC.get(LlmAuditService.CORRELATION_ID_MDC_KEY);
        String correlationId = parseCorrelationId(request.getHeader(HEADER_NAME));
        MDC.put(LlmAuditService.CORRELATION_ID_MDC_KEY, correlationId);
        response.setHeader(HEADER_NAME, correlationId);
        try {
            filterChain.doFilter(request, response);
        } finally {
            if (previousCorrelationId == null) {
                MDC.remove(LlmAuditService.CORRELATION_ID_MDC_KEY);
            } else {
                MDC.put(LlmAuditService.CORRELATION_ID_MDC_KEY, previousCorrelationId);
            }
        }
    }

    private static String parseCorrelationId(String suppliedId) {
        if (suppliedId != null) {
            try {
                UUID parsed = UUID.fromString(suppliedId);
                if (parsed.toString().equalsIgnoreCase(suppliedId)) {
                    return parsed.toString();
                }
            } catch (IllegalArgumentException ignored) {
                // Generate a new identifier when the supplied header is not a UUID.
            }
        }
        return UUID.randomUUID().toString();
    }
}
