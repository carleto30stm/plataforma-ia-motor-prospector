package group.ayi.prospector.domain.shared;

import java.time.Instant;
import java.util.Objects;

/**
 * Where a piece of information came from.
 *
 * <p>Every artifact that feeds a conclusion carries its {@code SourceRef}, so reasoning
 * remains traceable to its evidence.
 */
public record SourceRef(SourceKind kind, String ref, Instant date) {

    public SourceRef {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(ref, "ref");
        Objects.requireNonNull(date, "date");
    }
}
