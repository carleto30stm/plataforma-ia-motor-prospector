package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.domain.provider.ProviderError;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.util.List;
import java.util.Objects;

/**
 * {@link SearchProvider} backed by the Node {@code playwright-worker} over REST.
 *
 * <p>Lives in infrastructure. No worker/HTTP type crosses into the domain: it maps a domain
 * {@link SearchQuery} to the worker call and returns domain {@link SearchResult}s. Failures
 * become a {@link ProviderError}. See docs/decisions/0002-playwright-worker-rest-first.md.
 */
public class RemoteSearchProvider implements SearchProvider {

    private static final String PROVIDER = "playwright-worker";

    private final RestClient client;
    private final Clock clock;

    public RemoteSearchProvider(RestClient client, Clock clock) {
        this.client = Objects.requireNonNull(client, "client");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public boolean supports(SearchKind kind) {
        return kind == SearchKind.WEB || kind == SearchKind.MAPS;
    }

    @Override
    public List<SearchResult> search(SearchQuery query) {
        try {
            List<WorkerResult> results = client.post()
                    .uri("/search")
                    .body(new WorkerQuery(query.kind().name(), query.terms(), query.location().orElse(null), query.limit()))
                    .retrieve()
                    .body(new ParameterizedTypeReference<List<WorkerResult>>() {
                    });

            if (results == null) {
                return List.of();
            }
            return results.stream().map(this::toResult).toList();
        } catch (RestClientException e) {
            throw new ProviderError(PROVIDER, ProviderError.Code.UNAVAILABLE, true, e.getMessage(), e);
        }
    }

    private SearchResult toResult(WorkerResult result) {
        String snippet = result.snippet() == null ? "" : result.snippet();
        return new SearchResult(result.title(), result.url(), snippet,
                new SourceRef(SourceKind.URL, result.url(), clock.instant()));
    }

    private record WorkerQuery(String kind, String terms, String location, int limit) {
    }

    private record WorkerResult(String title, String url, String snippet) {
    }
}
