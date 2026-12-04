package org.nvision.learn.agents.sample_agents.controller;

import com.google.adk.agents.BaseAgent;
import com.google.adk.events.Event;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;
import org.nvision.learn.agents.sample_agents.agent.HelloWorldAgent;
import org.nvision.learn.agents.sample_agents.agent.WeatherForecastAgent;
import org.nvision.learn.agents.sample_agents.agent.WebSearchAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AgentController {

    private static final Logger log = LoggerFactory.getLogger(AgentController.class);
    private final WeatherForecastAgent weatherForecastAgent;
    private final WebSearchAgent webSearchAgent;

    public AgentController(WeatherForecastAgent weatherForecastAgent, WebSearchAgent webSearchAgent) {
        this.weatherForecastAgent = weatherForecastAgent;
        this.webSearchAgent = webSearchAgent;
    }

    @GetMapping("/agent/chat")
    public String chat(@RequestParam(name="prompt") String userPrompt) {
        return runAgent(HelloWorldAgent.ROOT_AGENT, userPrompt);
    }

    @GetMapping("/agent/weather")
    public String weather(@RequestParam(name="prompt") String userPrompt) {
        return runAgent(weatherForecastAgent.rootAgent(), userPrompt);
    }

    @GetMapping("/agent/search")
    public String search(@RequestParam(name="prompt") String userPrompt) {
        return runAgent(webSearchAgent.rootAgent(), userPrompt);
    }

    private String runAgent(BaseAgent agent, String userPrompt) {
        InMemoryRunner runner = new InMemoryRunner(agent);
        Session session = runner.sessionService()
                .createSession(runner.appName(), "STUDENT")
                .blockingGet();

        Content prompt = Content.fromParts(Part.fromText(userPrompt));
        Flowable<Event> events = runner.runAsync(session.userId(), session.id(), prompt);

        StringBuilder response = new StringBuilder();
        events.blockingForEach(event -> {
            String content = event.stringifyContent();
            log.info("Agent response {}", content);
            response.append(content);
        });
        return response.toString();
    }
}
