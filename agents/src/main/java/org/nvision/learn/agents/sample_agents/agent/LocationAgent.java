package org.nvision.learn.agents.sample_agents.agent;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import org.nvision.learn.agents.sample_agents.tools.WeatherTools;
import org.springframework.stereotype.Component;

@Component
public class LocationAgent {

    private final WeatherTools weatherTools;
    private volatile BaseAgent rootAgent;

    public LocationAgent(WeatherTools weatherTools) {
        this.weatherTools = weatherTools;
    }

    public BaseAgent rootAgent() {
        if (rootAgent == null) {
            synchronized (this) {
                if (rootAgent == null) {
                    rootAgent = initAgent();
                }
            }
        }
        return rootAgent;
    }

    private BaseAgent initAgent() {
        return LlmAgent.builder()
                .name("Geo_location_agent")
                .description("Fetches Geographic latitude and longitude coordinates for a given city and country combination")
                .model("gemini-3.5-flash-lite")
                .instruction("""
                        You are a helpful agent that fetches latitude and longitude coordinates for a give
                        city and country combination. You will use a tool lat-long-tool for this purpose
                        """)
                .tools(weatherTools.locationToolset())
                .outputKey("geo_coordinates")
                .build();
    }
}
