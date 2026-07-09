package group.ayi.prospector.domain.knowledge;

import group.ayi.prospector.domain.shared.DocumentType;
import group.ayi.prospector.domain.shared.SourceRef;

import java.util.Objects;

/**
 * A document as provided by the user, before any interpretation.
 *
 * <p>Input of the Ingestion Engine.
 */
public record RawDocument(DocumentType type, byte[] content, SourceRef source) {

    public RawDocument {
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(source, "source");
    }
}
