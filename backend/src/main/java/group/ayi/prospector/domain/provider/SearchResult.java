package group.ayi.prospector.domain.provider;

import group.ayi.prospector.domain.shared.SourceRef;

import java.util.Map;
import java.util.Objects;

/**
 * A single result from a {@link SearchProvider}. Carries its {@link SourceRef} so it can
 * later become traceable Evidence.
 *
 * <p>{@code metadata} is an escape hatch for cheap extras a provider already returns in the
 * same response (e.g. Google Places' {@code types}, {@code nationalPhoneNumber}) that aren't
 * worth an LLM call to rediscover. No taxonomy of its own; callers read the keys they
 * recognize and ignore the rest.
 */
public record SearchResult(String title, String url, String snippet, SourceRef source, Map<String, String> metadata) {

    public SearchResult {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(url, "url");
        Objects.requireNonNull(snippet, "snippet");
        Objects.requireNonNull(source, "source");
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
    }

    /** Result with no provider metadata. */
    public SearchResult(String title, String url, String snippet, SourceRef source) {
        this(title, url, snippet, source, Map.of());
    }
}
