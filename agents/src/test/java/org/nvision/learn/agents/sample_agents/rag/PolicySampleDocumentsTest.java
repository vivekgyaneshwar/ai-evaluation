package org.nvision.learn.agents.sample_agents.rag;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PolicySampleDocumentsTest {

    @Test
    void samplePolicyPdfsAreReadableAndClearlyMarkedAsExamples() throws IOException {
        Path policyDirectory = Path.of("documents", "policies");
        List<Path> policyPdfs;
        try (Stream<Path> paths = Files.list(policyDirectory)) {
            policyPdfs = paths
                    .filter(path -> path.getFileName().toString().endsWith(".pdf"))
                    .sorted()
                    .toList();
        }

        assertEquals(3, policyPdfs.size());
        for (Path policyPdf : policyPdfs) {
            try (PDDocument document = Loader.loadPDF(policyPdf.toFile())) {
                String text = new PDFTextStripper().getText(document);
                assertFalse(text.isBlank(), policyPdf.toString());
                assertTrue(text.contains("FICTIONAL SAMPLE POLICY"), policyPdf.toString());
            }
        }
    }
}
