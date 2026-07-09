package group.ayi.prospector.domain.knowledge;

import group.ayi.prospector.domain.shared.SourceRef;

import java.util.List;
import java.util.Objects;

/**
 * Normalized content produced by the Ingestion Engine.
 *
 * <p>Ready to be interpreted by the Knowledge Engine. Preserves its origin.
 */
public record ParsedDocument(String text, List<Section> sections, SourceRef source) {

    public ParsedDocument {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(source, "source");
        sections = List.copyOf(sections == null ? List.of() : sections);
    }
}
