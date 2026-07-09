package group.ayi.prospector.domain.research;

import group.ayi.prospector.domain.shared.SourceRef;

import java.util.Objects;

/**
 * Information obtained from an external source that supports a hypothesis.
 *
 * <p>Immutable. Always keeps its origin. Produced by the Research Engine.
 */
public record Evidence(String content, SourceRef source) {

    public Evidence {
        Objects.requireNonNull(content, "content");
        Objects.requireNonNull(source, "source");
    }
}
