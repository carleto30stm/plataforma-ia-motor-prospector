package group.ayi.prospector.domain.provider;

import java.util.Objects;
import java.util.Optional;

/** A query issued to a {@link SearchProvider}. */
public record SearchQuery(SearchKind kind, String terms, Optional<String> location, int limit) {

    public SearchQuery {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(terms, "terms");
        location = location == null ? Optional.empty() : location;
    }
}
