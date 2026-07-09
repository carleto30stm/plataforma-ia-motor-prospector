package group.ayi.prospector.domain.provider;

import group.ayi.prospector.domain.shared.SourceRef;

import java.util.Objects;
import java.util.Optional;

/**
 * A piece of knowledge or evidence supplied to the model as context.
 *
 * <p>When it comes from an external source it carries a {@link SourceRef} so any conclusion
 * can cite where it came from. Derived context (e.g. an Ideal Customer Profile) has no
 * external source.
 */
public record ContextBlock(String content, Optional<SourceRef> source) {

    public ContextBlock {
        Objects.requireNonNull(content, "content");
        source = source == null ? Optional.empty() : source;
    }

    /** Derived context, with no external source. */
    public static ContextBlock of(String content) {
        return new ContextBlock(content, Optional.empty());
    }

    /** Sourced context, traceable to where it came from. */
    public static ContextBlock of(String content, SourceRef source) {
        return new ContextBlock(content, Optional.of(source));
    }
}
