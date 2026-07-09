package group.ayi.prospector.engines.ingestion;

import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.provider.DocumentParser;
import group.ayi.prospector.domain.shared.DocumentType;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Ingestion Engine.
 *
 * <p>Answers: "What does the user's material say, in clean text?"
 *
 * <p>Turns raw documents into a normalized {@link KnowledgeBase}. It does not interpret
 * the business; it only parses and normalizes. Plain Java, no framework dependency.
 */
public class IngestionEngine {

    private final List<DocumentParser> parsers;

    public IngestionEngine(List<DocumentParser> parsers) {
        this.parsers = List.copyOf(Objects.requireNonNull(parsers, "parsers"));
    }

    /**
     * Parses every document into normalized content and assembles the source KnowledgeBase.
     *
     * @throws IllegalArgumentException if no parser supports a document's type
     */
    public KnowledgeBase ingest(String workspaceId, List<RawDocument> documents) {
        Objects.requireNonNull(workspaceId, "workspaceId");
        Objects.requireNonNull(documents, "documents");

        List<ParsedDocument> parsed = new ArrayList<>(documents.size());
        for (RawDocument document : documents) {
            parsed.add(parserFor(document.type()).parse(document));
        }
        return new KnowledgeBase(workspaceId, parsed);
    }

    private DocumentParser parserFor(DocumentType type) {
        return parsers.stream()
                .filter(parser -> parser.supports(type))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No DocumentParser supports " + type));
    }
}
