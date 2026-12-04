package org.nvision.learn.agents.sample_agents.rag;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker();

    @Test
    void splitsLongTextWithOverlappingContext() {
        String text = "a".repeat(3000);

        List<String> chunks = chunker.split(text);

        assertTrue(chunks.size() > 1);
        assertTrue(chunks.get(1).startsWith(chunks.get(0).substring(chunks.get(0).length() - 150)));
    }

    @Test
    void returnsNoChunksForBlankText() {
        assertTrue(chunker.split(" \n\t ").isEmpty());
    }

    @Test
    void trimsShortTextWithoutSplitting() {
        assertEquals(List.of("small document"), chunker.split("  small document  "));
    }
}
