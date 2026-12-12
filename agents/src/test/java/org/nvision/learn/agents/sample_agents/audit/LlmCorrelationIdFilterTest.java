package org.nvision.learn.agents.sample_agents.audit;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class LlmCorrelationIdFilterTest {

    @AfterEach
    void clearCorrelationId() {
        MDC.remove(LlmAuditService.CORRELATION_ID_MDC_KEY);
    }

    @Test
    void propagatesValidRequestIdAndReturnsItInResponse() throws Exception {
        String correlationId = "e9c2c983-4144-49eb-b0a2-f08ccba329d8";
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader(LlmCorrelationIdFilter.HEADER_NAME, correlationId);
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> observedId = new AtomicReference<>();

        new LlmCorrelationIdFilter().doFilter(
                request,
                response,
                (servletRequest, servletResponse) ->
                        observedId.set(MDC.get(LlmAuditService.CORRELATION_ID_MDC_KEY)));

        assertEquals(correlationId, observedId.get());
        assertEquals(correlationId, response.getHeader(LlmCorrelationIdFilter.HEADER_NAME));
        assertNull(MDC.get(LlmAuditService.CORRELATION_ID_MDC_KEY));
    }
}
