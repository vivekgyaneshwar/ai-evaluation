package org.nvision.learn.agents.sample_agents.agent;

import com.google.adk.agents.BaseAgent;
import com.google.adk.agents.LlmAgent;
import com.google.adk.tools.GoogleSearchTool;
import org.springframework.stereotype.Component;

@Component
public class WebSearchAgent {

    private volatile BaseAgent rootAgent;

    public BaseAgent rootAgent() {
        if (rootAgent == null) {
            synchronized (this) {
                if (rootAgent == null) {
                    rootAgent = LlmAgent.builder()
                            .name("web_search_agent")
                            .description("Searches the web and summarizes relevant results")
                            .model("gemini-3.1-flash-lite")
                            .instruction("""
                                    You are a concise web research assistant. Use Google Search to answer the user's
                                    query. Summarize the most relevant information and include source URLs in your
                                    response. Do not invent sources or present unsupported claims as facts.
                                    """)
                            .tools(GoogleSearchTool.INSTANCE)
                            .build();
                }
            }
        }
        return rootAgent;
    }
}
