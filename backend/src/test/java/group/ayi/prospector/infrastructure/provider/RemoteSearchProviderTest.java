package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.domain.provider.ProviderError;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.http.HttpMethod.POST;

/**
 * Unit test for the worker adapter, with a mocked HTTP server standing in for the worker.
 */
class RemoteSearchProviderTest {

    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    private static SearchQuery query() {
        return new SearchQuery(SearchKind.WEB, "food manufacturing companies", Optional.empty(), 10);
    }

    @Test
    void mapsWorkerResponseToSearchResults() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://worker");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://worker/search"))
                .andExpect(method(POST))
                .andRespond(withSuccess(
                        "[{\"title\":\"Acme Foods\",\"url\":\"https://acme.com\",\"snippet\":\"packaged food\"}]",
                        MediaType.APPLICATION_JSON));
        RemoteSearchProvider provider = new RemoteSearchProvider(builder.build(), clock);

        List<SearchResult> results = provider.search(query());

        assertEquals(1, results.size());
        assertEquals("Acme Foods", results.get(0).title());
        assertEquals("https://acme.com", results.get(0).url());
        assertEquals("https://acme.com", results.get(0).source().ref());
        server.verify();
    }

    @Test
    void translatesTransportFailureIntoProviderError() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://worker");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo("http://worker/search")).andRespond(withServerError());
        RemoteSearchProvider provider = new RemoteSearchProvider(builder.build(), clock);

        ProviderError error = assertThrows(ProviderError.class, () -> provider.search(query()));
        assertEquals(ProviderError.Code.UNAVAILABLE, error.code());
    }
}
