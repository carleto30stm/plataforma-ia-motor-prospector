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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestToUriTemplate;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Unit test for the Google adapter, with mocked HTTP servers standing in for the APIs.
 */
class GoogleSearchProviderTest {

    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    private record Harness(GoogleSearchProvider provider, MockRestServiceServer web, MockRestServiceServer maps) {
    }

    private Harness harness() {
        RestClient.Builder webBuilder = RestClient.builder().baseUrl("https://www.googleapis.com");
        RestClient.Builder mapsBuilder = RestClient.builder().baseUrl("https://places.googleapis.com");
        MockRestServiceServer web = MockRestServiceServer.bindTo(webBuilder).build();
        MockRestServiceServer maps = MockRestServiceServer.bindTo(mapsBuilder).build();
        GoogleSearchProvider provider = new GoogleSearchProvider(
                webBuilder.build(), mapsBuilder.build(), "test-key", "test-cx", clock);
        return new Harness(provider, web, maps);
    }

    @Test
    void supportsDependOnConfiguredCredentials() {
        Harness full = harness();
        assertTrue(full.provider().supports(SearchKind.WEB));
        assertTrue(full.provider().supports(SearchKind.MAPS));
        assertFalse(full.provider().supports(SearchKind.SOCIAL));

        GoogleSearchProvider withoutCx = new GoogleSearchProvider(
                RestClient.builder().build(), RestClient.builder().build(), "test-key", "", clock);
        assertFalse(withoutCx.supports(SearchKind.WEB));
        assertTrue(withoutCx.supports(SearchKind.MAPS));
    }

    @Test
    void webSearchMapsItemsAndAppendsLocationToTerms() {
        Harness h = harness();
        h.web().expect(requestToUriTemplate(
                        "https://www.googleapis.com/customsearch/v1?key=test-key&cx=test-cx&q={q}&num=10&start=1",
                        "manufactura de alimentos companies Argentina"))
                .andRespond(withSuccess("""
                        {"items":[{"title":"Acme Foods","link":"https://acme.com.ar","snippet":"fabrica de alimentos"}]}
                        """, MediaType.APPLICATION_JSON));
        // Second page: empty -> stops.
        h.web().expect(requestToUriTemplate(
                        "https://www.googleapis.com/customsearch/v1?key=test-key&cx=test-cx&q={q}&num=10&start=2",
                        "manufactura de alimentos companies Argentina"))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

        List<SearchResult> results = h.provider().search(new SearchQuery(
                SearchKind.WEB, "manufactura de alimentos companies", Optional.of("Argentina"), 20));

        assertEquals(1, results.size());
        assertEquals("Acme Foods", results.get(0).title());
        assertEquals("https://acme.com.ar", results.get(0).url());
        h.web().verify();
    }

    @Test
    void placesSearchMapsPlacesWithAddressAsSnippet() {
        Harness h = harness();
        h.maps().expect(requestTo("https://places.googleapis.com/v1/places:searchText"))
                .andExpect(method(POST))
                .andExpect(header("X-Goog-Api-Key", "test-key"))
                .andRespond(withSuccess("""
                        {"places":[
                          {"displayName":{"text":"Metalurgica Sur"},
                           "formattedAddress":"Av. Siempreviva 742, Quilmes, Buenos Aires",
                           "websiteUri":"https://metalurgicasur.com.ar",
                           "googleMapsUri":"https://maps.google.com/?cid=1"},
                          {"displayName":{"text":"Textil Norte"},
                           "formattedAddress":"Ruta 9 km 12, Cordoba",
                           "googleMapsUri":"https://maps.google.com/?cid=2"}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<SearchResult> results = h.provider().search(new SearchQuery(
                SearchKind.MAPS, "manufactura", Optional.of("Argentina"), 20));

        assertEquals(2, results.size());
        assertEquals("Metalurgica Sur", results.get(0).title());
        assertEquals("https://metalurgicasur.com.ar", results.get(0).url());
        assertEquals("Av. Siempreviva 742, Quilmes, Buenos Aires", results.get(0).snippet());
        // Without a website, the maps link identifies the company.
        assertEquals("https://maps.google.com/?cid=2", results.get(1).url());
        h.maps().verify();
    }

    @Test
    void placesSearchFoldsTypesAndPhoneIntoMetadataWhenPresent() {
        Harness h = harness();
        h.maps().expect(requestTo("https://places.googleapis.com/v1/places:searchText"))
                .andRespond(withSuccess("""
                        {"places":[
                          {"displayName":{"text":"Metalurgica Sur"},
                           "formattedAddress":"Av. Siempreviva 742, Quilmes, Buenos Aires",
                           "types":["metal_fabricator","point_of_interest"],
                           "nationalPhoneNumber":"11 5555-5555"},
                          {"displayName":{"text":"Textil Norte"},
                           "formattedAddress":"Ruta 9 km 12, Cordoba"}
                        ]}
                        """, MediaType.APPLICATION_JSON));

        List<SearchResult> results = h.provider().search(new SearchQuery(
                SearchKind.MAPS, "manufactura", Optional.empty(), 20));

        assertEquals("metal_fabricator,point_of_interest", results.get(0).metadata().get("category"));
        assertEquals("11 5555-5555", results.get(0).metadata().get("phone"));
        // No types/phone in the response for this one: metadata stays empty, not null keys.
        assertTrue(results.get(1).metadata().isEmpty());
    }

    @Test
    void translatesApiFailureIntoProviderError() {
        Harness h = harness();
        h.maps().expect(requestTo("https://places.googleapis.com/v1/places:searchText"))
                .andRespond(withServerError());

        ProviderError error = assertThrows(ProviderError.class, () -> h.provider().search(
                new SearchQuery(SearchKind.MAPS, "manufactura", Optional.empty(), 10)));
        assertEquals(ProviderError.Code.UNAVAILABLE, error.code());
        assertTrue(error.retryable());
    }
}
