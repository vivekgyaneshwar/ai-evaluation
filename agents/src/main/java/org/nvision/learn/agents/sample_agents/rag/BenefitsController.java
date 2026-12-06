package org.nvision.learn.agents.sample_agents.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/agent/benefits")
public class BenefitsController {

    private static final Logger log = LoggerFactory.getLogger(BenefitsController.class);

    private final RagService ragService;

    public BenefitsController(RagService ragService) {
        this.ragService = ragService;
    }

    @GetMapping("/ask")
    public RagService.RagAnswer ask(@RequestParam String question) {
        log.info("Received benefits question request");
        return ragService.answerBenefits(question);
    }
}
