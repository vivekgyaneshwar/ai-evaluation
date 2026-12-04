package org.nvision.learn.agents.sample_agents.agent;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import org.nvision.learn.agents.sample_agents.tools.WeatherTools;
import org.springframework.stereotype.Component;

@Component
public class WeatherForecastAgent {

    private final WeatherTools weatherTools;
    private volatile BaseAgent rootAgent;

    public WeatherForecastAgent(WeatherTools weatherTools) {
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
                .name("weather_forecast_agent")
                .description("Gets a weather forecast for a city or geographic coordinates")
                .model("gemini-3.5-flash-lite")
                .instruction("""
                        You are a helpful weather assistant. Use the available weather tools for current forecast data.
                        For a city, use lat-long-tool with its city and country, then use forecast-tool with the returned
                        latitude and longitude. For coordinates, call forecast-tool directly. Ask for the country or
                        coordinates if the location is ambiguous. Never invent forecast values.
                        Return a concise forecast with date, maximum and minimum temperatures, and a short analysis.
                        """)
                .tools(weatherTools.toolset())
                .outputKey("forecast_result")
                .build();
    }
}
