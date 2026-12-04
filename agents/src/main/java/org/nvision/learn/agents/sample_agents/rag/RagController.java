package org.nvision.learn.agents.sample_agents.rag;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/agent/rag")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ingest")
    public RagService.IngestResult ingest() throws IOException {
        return ragService.ingest();
    }

    @GetMapping("/ask")
    public RagService.RagAnswer ask(@RequestParam String question) {
        return ragService.answer(question);
    }

    @GetMapping("/policy/ask")
    public RagService.RagAnswer askPolicy(@RequestParam String question) {
        return ragService.answerPolicy(question);
    }
}
