package org.nvision.learn.agents.sample_agents.controller;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.events.Event;
import com.google.adk.runner.InMemoryRunner;
import com.google.adk.sessions.Session;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import io.reactivex.rxjava3.core.Flowable;
import org.nvision.learn.agents.sample_agents.audit.LlmAuditService;
import org.nvision.learn.agents.sample_agents.agent.CoreAgent;
import org.nvision.learn.agents.sample_agents.agent.HelloWorldAgent;
import org.nvision.learn.agents.sample_agents.agent.WeatherForecastAgent;
import org.nvision.learn.agents.sample_agents.agent.WebSearchAgent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
public class AgentController {

    private static final Logger log = LoggerFactory.getLogger(AgentController.class);
    private final LlmAuditService auditService;
    private final CoreAgent coreAgent;
    private final WeatherForecastAgent weatherForecastAgent;
    private final WebSearchAgent webSearchAgent;

    public AgentController(
            LlmAuditService auditService,
            CoreAgent coreAgent,
            WeatherForecastAgent weatherForecastAgent,
            WebSearchAgent webSearchAgent) {
        this.auditService = auditService;
        this.coreAgent = coreAgent;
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

    @GetMapping("/agent/core")
    public String core(@RequestParam(name="prompt") String userPrompt) {
        return runAgent(coreAgent.rootAgent(), userPrompt);
    }

    private String runAgent(BaseAgent agent, String userPrompt) {
        InMemoryRunner runner = new InMemoryRunner(agent);
        Session session = runner.sessionService()
                .createSession(runner.appName(), "STUDENT")
                .blockingGet();

        Content prompt = Content.fromParts(Part.fromText(userPrompt));
        Flowable<Event> events = runner.runAsync(session.userId(), session.id(), prompt);

        StringBuilder response = new StringBuilder();
        String correlationId = auditService.currentCorrelationId();
        long invocationStarted = System.nanoTime();
        try {
            events.blockingForEach(event -> {
                if (event.author() == null || "user".equals(event.author())) {
                    return;
                }

                String eventText = responseText(event);
                if (eventText.isBlank() && event.functionCalls().isEmpty()) {
                    return;
                }

                String status = event.errorCode().isPresent() ? "failure" : "success";
                List<String> eventContext = event.functionResponses().isEmpty()
                        ? List.of()
                        : List.of(event.stringifyContent());
                auditService.record(
                        correlationId,
                        "adk_model_response",
                        event.author(),
                        modelFor(agent, event.author()),
                        status,
                        elapsedMillis(invocationStarted),
                        eventText,
                        userPrompt,
                        eventContext,
                        Map.of(
                                "finalResponse", event.finalResponse(),
                                "functionCallCount", event.functionCalls().size(),
                                "functionResponseCount", event.functionResponses().size()),
                        event.errorCode().isPresent() ? "ADK_EVENT_ERROR" : null);

                if (agent.name().equals(event.author()) && event.finalResponse()) {
                    log.info("Agent response captured: agent={} correlationId={}", agent.name(), correlationId);
                    response.append(eventText);
                }
            });
        } catch (RuntimeException e) {
            auditService.record(
                    correlationId,
                    "adk_invocation",
                    agent.name(),
                    modelFor(agent, agent.name()),
                    "failure",
                    elapsedMillis(invocationStarted),
                    null,
                    userPrompt,
                    List.of(),
                    Map.of(),
                    e.getClass().getSimpleName());
            throw e;
        }
        return response.toString();
    }

    private static String responseText(Event event) {
        return event.content()
                .flatMap(Content::parts)
                .stream()
                .flatMap(List::stream)
                .map(part -> part.text().orElse(""))
                .collect(Collectors.joining());
    }

    private static String modelFor(BaseAgent rootAgent, String agentName) {
        return rootAgent.findAgent(agentName)
                .filter(LlmAgent.class::isInstance)
                .map(LlmAgent.class::cast)
                .flatMap(agent -> agent.model().flatMap(model -> model.modelName()))
                .orElse("unknown");
    }

    private static long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }
}
