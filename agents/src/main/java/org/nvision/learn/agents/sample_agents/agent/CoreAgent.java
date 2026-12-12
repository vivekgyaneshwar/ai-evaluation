package org.nvision.learn.agents.sample_agents.agent;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import org.springframework.stereotype.Component;

@Component
public class CoreAgent {

    private final WeatherForecastAgent weatherForecastAgent;
    private final WebSearchAgent webSearchAgent;
    private volatile BaseAgent rootAgent;

    public CoreAgent(WeatherForecastAgent weatherForecastAgent, WebSearchAgent webSearchAgent) {
        this.weatherForecastAgent = weatherForecastAgent;
        this.webSearchAgent = webSearchAgent;
    }

    public BaseAgent rootAgent() {
        if (rootAgent == null) {
            synchronized (this) {
                if (rootAgent == null) {
                    rootAgent = LlmAgent.builder()
                            .name("core_agent")
                            .description("Coordinates specialist agents to answer weather and web research questions")
                            .model("gemini-3.5-flash-lite")
                            .instruction("""
                                    You are the core assistant and coordinator. Delegate current weather questions to
                                    weather_forecast_agent, and current-events or general web research questions to
                                    web_search_agent. For a question that needs both, consult both specialists and
                                    combine their results into one concise answer. Do not invent weather data or
                                    research sources. If a specialist needs more location detail, ask the user.
                                    """)
                            .subAgents(weatherForecastAgent.rootAgent(), webSearchAgent.rootAgent())
                            .build();
                }
            }
        }
        return rootAgent;
    }
}
