package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.provider.DocumentParser;
import group.ayi.prospector.domain.shared.DocumentType;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * In-process {@link DocumentParser} for text-based formats (Markdown, plain text).
 *
 * <p>Needs no external Worker. Binary formats (PDF, scanned images) are handled by a
 * dedicated Worker behind this same interface.
 */
@Component
public class MarkdownDocumentParser implements DocumentParser {

    private static final Set<DocumentType> SUPPORTED =
            EnumSet.of(DocumentType.MARKDOWN, DocumentType.PLAIN_TEXT);

    @Override
    public boolean supports(DocumentType type) {
        return SUPPORTED.contains(type);
    }

    @Override
    public ParsedDocument parse(RawDocument document) {
        String raw = new String(document.content(), StandardCharsets.UTF_8);
        String normalized = normalize(raw);
        return new ParsedDocument(normalized, List.of(), document.source());
    }

    private String normalize(String raw) {
        return raw.replace("\r\n", "\n").replace('\r', '\n').strip();
    }
}
