package group.ayi.prospector.api;

import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.shared.DocumentType;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;

import java.nio.charset.StandardCharsets;
import java.time.Instant;

/** A document submitted through the API. Adapts an HTTP payload to a domain {@code RawDocument}. */
public record DocumentInput(DocumentType type, String name, String content) {

    public RawDocument toRawDocument() {
        return new RawDocument(
                type,
                content.getBytes(StandardCharsets.UTF_8),
                new SourceRef(SourceKind.UPLOAD, name == null ? "upload" : name, Instant.now()));
    }
}
