package org.nvision.learn.agents.sample_agents.rag;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {

    private static final int CHUNK_SIZE = 1200;
    private static final int OVERLAP = 150;

    public List<String> split(String text) {
        String normalized = text.replace("\r\n", "\n").replace('\r', '\n').trim();
        if (normalized.isEmpty()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < normalized.length()) {
            int end = Math.min(start + CHUNK_SIZE, normalized.length());
            if (end < normalized.length()) {
                int boundary = normalized.lastIndexOf('\n', end);
                if (boundary < start + CHUNK_SIZE / 2) {
                    boundary = normalized.lastIndexOf(' ', end);
                }
                if (boundary >= start + CHUNK_SIZE / 2) {
                    end = boundary;
                }
            }

            String chunk = normalized.substring(start, end).trim();
            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }
            if (end == normalized.length()) {
                break;
            }
            start = Math.max(start + 1, end - OVERLAP);
        }
        return List.copyOf(chunks);
    }
}
