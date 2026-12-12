package org.nvision.learn.agents.sample_agents.agent;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CoreAgentTest {

    @Test
    void buildsCoordinatorWithWeatherAndWebSearchDelegates() {
        BaseAgent weatherDelegate = delegate("weather_delegate");
        BaseAgent searchDelegate = delegate("search_delegate");
        WeatherForecastAgent weatherAgent = mock(WeatherForecastAgent.class);
        WebSearchAgent webSearchAgent = mock(WebSearchAgent.class);
        when(weatherAgent.rootAgent()).thenReturn(weatherDelegate);
        when(webSearchAgent.rootAgent()).thenReturn(searchDelegate);

        CoreAgent coreAgent = new CoreAgent(weatherAgent, webSearchAgent);
        BaseAgent coordinator = coreAgent.rootAgent();

        assertEquals("core_agent", coordinator.name());
        assertEquals(
                List.of("weather_delegate", "search_delegate"),
                coordinator.subAgents().stream().map(BaseAgent::name).toList());
        assertSame(coordinator, coreAgent.rootAgent());
        verify(weatherAgent).rootAgent();
        verify(webSearchAgent).rootAgent();
    }

    private static BaseAgent delegate(String name) {
        return LlmAgent.builder()
                .name(name)
                .model("gemini-3.5-flash-lite")
                .instruction("Test delegate")
                .build();
    }
}
