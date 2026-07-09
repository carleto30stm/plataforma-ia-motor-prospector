package group.ayi.prospector.engines.ingestion;

import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.shared.DocumentType;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import group.ayi.prospector.infrastructure.provider.MarkdownDocumentParser;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Pure unit test: the Ingestion Engine is a POJO and needs no Spring context.
 */
class IngestionEngineTest {

    private final IngestionEngine engine =
            new IngestionEngine(List.of(new MarkdownDocumentParser()));

    @Test
    void ingestsMarkdownIntoKnowledgeBase() {
        RawDocument document = new RawDocument(
                DocumentType.MARKDOWN,
                "# Hello\r\n\r\nWorld  ".getBytes(StandardCharsets.UTF_8),
                new SourceRef(SourceKind.UPLOAD, "readme.md", Instant.EPOCH));

        KnowledgeBase knowledgeBase = engine.ingest("ws-1", List.of(document));

        assertEquals("ws-1", knowledgeBase.workspaceId());
        assertEquals(1, knowledgeBase.documents().size());
        assertEquals("# Hello\n\nWorld", knowledgeBase.documents().get(0).text());
    }

    @Test
    void failsWhenNoParserSupportsType() {
        RawDocument pdf = new RawDocument(
                DocumentType.PDF,
                new byte[0],
                new SourceRef(SourceKind.UPLOAD, "brochure.pdf", Instant.EPOCH));

        assertThrows(IllegalArgumentException.class,
                () -> engine.ingest("ws-1", List.of(pdf)));
    }
}
