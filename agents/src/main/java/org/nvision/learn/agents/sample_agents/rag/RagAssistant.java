package org.nvision.learn.agents.sample_agents.rag;

import dev.langchain4j.service.Result;

public interface RagAssistant {

    Result<String> answer(String question);
}
