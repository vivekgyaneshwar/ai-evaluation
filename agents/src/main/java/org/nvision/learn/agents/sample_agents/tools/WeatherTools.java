package org.nvision.learn.agents.sample_agents.tools;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.adk.tools.mcp.McpToolset;
import com.google.adk.tools.mcp.SseServerParameters;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class WeatherTools {

    private final String serverUrl;

    public WeatherTools(@Value("${weather.mcp.server.url:http://localhost:8080/sse}") String serverUrl) {
        this.serverUrl = serverUrl;
    }

    private SseServerParameters serverParameters() {
        return SseServerParameters.builder()
                .url(serverUrl)
                .build();
    }

    public McpToolset toolset() {
        return new McpToolset(serverParameters(), new ObjectMapper());
    }

    public McpToolset locationToolset() {
        return new McpToolset(serverParameters(), new ObjectMapper(), List.of("lat-long-tool"));
    }
}

