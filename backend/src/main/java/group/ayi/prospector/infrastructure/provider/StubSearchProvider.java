package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;

import java.util.List;

/**
 * PLACEHOLDER {@link SearchProvider}. Returns nothing.
 *
 * <p>Used as a fallback when no {@code playwright-worker} URL is configured
 * ({@code prospector.search.worker.url}). See {@code SearchConfiguration}.
 */
public class StubSearchProvider implements SearchProvider {

    @Override
    public boolean supports(SearchKind kind) {
        return kind == SearchKind.WEB;
    }

    @Override
    public List<SearchResult> search(SearchQuery query) {
        return List.of();
    }
}
