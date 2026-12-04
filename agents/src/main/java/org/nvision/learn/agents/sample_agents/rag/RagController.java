package org.nvision.learn.agents.sample_agents.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/agent/rag")
public class RagController {

    private static final Logger log = LoggerFactory.getLogger(RagController.class);

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ingest")
    public RagService.IngestResult ingest() throws IOException {
        log.info("Received RAG document ingestion request");
        return ragService.ingest();
    }

    @GetMapping("/ask")
    public RagService.RagAnswer ask(@RequestParam String question) {
        log.info("Received general RAG question request");
        return ragService.answer(question);
    }

    @GetMapping("/policy/ask")
    public RagService.RagAnswer askPolicy(@RequestParam String question) {
        log.info("Received policy RAG question request");
        return ragService.answerPolicy(question);
    }
}
