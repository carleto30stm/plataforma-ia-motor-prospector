package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.infrastructure.provider.GoogleSearchProvider;
import group.ayi.prospector.infrastructure.provider.RemoteSearchProvider;
import group.ayi.prospector.infrastructure.provider.StubSearchProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

import java.time.Clock;

/**
 * Chooses the {@link SearchProvider}, by precedence:
 *
 * <ol>
 *   <li>Google APIs, when {@code prospector.search.google.api-key} is set
 *       (Places for MAPS; Custom Search for WEB when {@code cx} is also set)</li>
 *   <li>The {@code playwright-worker} over REST, when {@code prospector.search.worker.url} is set</li>
 *   <li>The placeholder stub (returns nothing)</li>
 * </ol>
 */
@Configuration
public class SearchConfiguration {

    @Bean
    public SearchProvider searchProvider(
            @Value("${prospector.search.google.api-key:}") String googleApiKey,
            @Value("${prospector.search.google.cx:}") String googleSearchEngineId,
            @Value("${prospector.search.worker.url:}") String workerUrl) {
        if (!googleApiKey.isBlank()) {
            return new GoogleSearchProvider(
                    RestClient.builder().baseUrl("https://www.googleapis.com").build(),
                    RestClient.builder().baseUrl("https://places.googleapis.com").build(),
                    googleApiKey, googleSearchEngineId, Clock.systemUTC());
        }
        if (!workerUrl.isBlank()) {
            return new RemoteSearchProvider(RestClient.builder().baseUrl(workerUrl).build(), Clock.systemUTC());
        }
        return new StubSearchProvider();
    }
}
