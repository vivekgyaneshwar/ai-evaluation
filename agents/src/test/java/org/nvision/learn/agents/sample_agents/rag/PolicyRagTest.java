package org.nvision.learn.agents.sample_agents.rag;

import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.service.AiServices;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolicyRagTest {

    @Test
    void onlyDocumentsUnderPoliciesDirectoryArePolicyDocuments() {
        assertEquals("policy", RagService.categoryForSource("policies/access-control.pdf"));
        assertEquals("policy", RagService.categoryForSource("policies/people/remote-work.pdf"));
        assertEquals("benefits", RagService.categoryForSource("policies/benefits/new-hire.md"));
        assertEquals("general", RagService.categoryForSource("world-sightseeing-guide.md"));
    }

    @Test
    void policyPromptRequiresEvidenceAndCallsOutConflicts() {
        String prompt = RagService.systemInstructions(true);

        assertTrue(prompt.contains("not legal advice"));
        assertTrue(prompt.contains("do not invent requirements"));
        assertTrue(prompt.contains("describe the conflict"));
        assertTrue(prompt.contains("[Source: path]"));
    }

    @Test
    void benefitsPromptUsesOnlyBenefitsExcerptsAndDoesNotInventPolicyTerms() {
        String prompt = RagService.benefitsSystemInstructions();

        assertTrue(prompt.contains("not legal advice"));
        assertTrue(prompt.contains("Do not"));
        assertTrue(prompt.contains("invent eligibility, coverage, costs, deadlines"));
        assertTrue(prompt.contains("contacting HR"));
        assertTrue(prompt.contains("[Source: path]"));
    }

    @Test
    void policySearchFiltersOutNonPolicyDocuments() {
        Map<String, Object> request = QdrantVectorStore.buildQueryRequest(List.of(0.25f), 5, "policy");

        assertEquals(Map.of("must", List.of(Map.of(
                "key", "category",
                "match", Map.of("value", "policy")))), request.get("filter"));
    }

    @Test
    void benefitsSearchFiltersOutOtherPolicyDocuments() {
        Map<String, Object> request = QdrantVectorStore.buildQueryRequest(List.of(0.25f), 5, "benefits");

        assertEquals(Map.of("must", List.of(Map.of(
                "key", "category",
                "match", Map.of("value", "benefits")))), request.get("filter"));
    }

    @Test
    void generalSearchDoesNotApplyPolicyFilter() {
        Map<String, Object> request = QdrantVectorStore.buildQueryRequest(List.of(0.25f), 5, null);

        assertFalse(request.containsKey("filter"));
    }

    @Test
    void langChainAiServiceRunsRetrieverAndReturnsItsSource() {
        String source = "policies/SEC-001-access-control-policy.pdf";
        Content retrieved = Content.from(TextSegment.from(
                "[Source: " + source + "]\nReport within one hour.",
                new Metadata(Map.of("source", source))));
        ChatModel chatModel = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from("Report within one hour."))
                        .build();
            }
        };
        RagAssistant assistant = AiServices.builder(RagAssistant.class)
                .chatModel(chatModel)
                .contentRetriever(query -> List.of(retrieved))
                .systemMessageProvider(ignored -> "Answer only from supplied policy excerpts.")
                .build();

        var result = assistant.answer("How soon should an incident be reported?");

        assertEquals("Report within one hour.", result.content());
        assertEquals(List.of(source), result.sources().stream()
                .map(content -> content.textSegment().metadata().getString("source"))
                .toList());
    }
}
