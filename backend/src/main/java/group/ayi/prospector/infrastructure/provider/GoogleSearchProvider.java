package group.ayi.prospector.infrastructure.provider;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import group.ayi.prospector.domain.provider.ProviderError;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.client.RestClientException;

import java.time.Clock;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * {@link SearchProvider} backed by official Google APIs:
 *
 * <ul>
 *   <li>{@code WEB} → Custom Search JSON API (needs api key + search engine id "cx")</li>
 *   <li>{@code MAPS} → Places API Text Search v1 (needs api key). Best source for small
 *       local companies without an indexed website; the structured address travels in the
 *       snippet so Discovery can fill {@code Company.location}.</li>
 * </ul>
 *
 * <p>Lives in infrastructure. No Google type crosses into the domain; failures become
 * {@link ProviderError}.
 */
public class GoogleSearchProvider implements SearchProvider {

    private static final String PROVIDER = "google-search";
    private static final int CUSTOM_SEARCH_PAGE_SIZE = 10;   // API maximum per request
    private static final int PLACES_MAX_PAGE_SIZE = 20;      // API maximum per request
    private static final String PLACES_FIELD_MASK =
            "places.displayName,places.formattedAddress,places.websiteUri,places.googleMapsUri,"
                    + "places.types,places.nationalPhoneNumber";

    private final RestClient customSearch;
    private final RestClient places;
    private final String apiKey;
    private final String searchEngineId;
    private final Clock clock;

    public GoogleSearchProvider(RestClient customSearch, RestClient places,
                                String apiKey, String searchEngineId, Clock clock) {
        this.customSearch = Objects.requireNonNull(customSearch, "customSearch");
        this.places = Objects.requireNonNull(places, "places");
        this.apiKey = apiKey == null ? "" : apiKey;
        this.searchEngineId = searchEngineId == null ? "" : searchEngineId;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public boolean supports(SearchKind kind) {
        return switch (kind) {
            case WEB -> !apiKey.isBlank() && !searchEngineId.isBlank();
            case MAPS -> !apiKey.isBlank();
            default -> false;
        };
    }

    @Override
    public List<SearchResult> search(SearchQuery query) {
        if (!supports(query.kind())) {
            return List.of();
        }
        try {
            return query.kind() == SearchKind.MAPS ? searchPlaces(query) : searchWeb(query);
        } catch (RestClientResponseException e) {
            boolean rateLimited = e.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value();
            throw new ProviderError(PROVIDER,
                    rateLimited ? ProviderError.Code.RATE_LIMIT : ProviderError.Code.UNAVAILABLE,
                    rateLimited || e.getStatusCode().is5xxServerError(), e.getMessage(), e);
        } catch (RestClientException e) {
            throw new ProviderError(PROVIDER, ProviderError.Code.UNAVAILABLE, true, e.getMessage(), e);
        }
    }

    private List<SearchResult> searchWeb(SearchQuery query) {
        String terms = query.location().map(location -> query.terms() + " " + location).orElse(query.terms());
        List<SearchResult> results = new ArrayList<>();
        int start = 1;
        while (results.size() < query.limit() && start <= 91) {   // API caps results at 100
            int pageSize = Math.min(CUSTOM_SEARCH_PAGE_SIZE, query.limit() - results.size());
            int from = start;
            CustomSearchResponse response = customSearch.get()
                    .uri(uri -> uri.path("/customsearch/v1")
                            .queryParam("key", apiKey)
                            .queryParam("cx", searchEngineId)
                            .queryParam("q", terms)
                            .queryParam("num", pageSize)
                            .queryParam("start", from)
                            .build())
                    .retrieve()
                    .body(CustomSearchResponse.class);
            List<WebItem> items = response == null || response.items() == null ? List.of() : response.items();
            if (items.isEmpty()) {
                break;
            }
            for (WebItem item : items) {
                results.add(new SearchResult(
                        item.title() == null ? "" : item.title(),
                        item.link(),
                        item.snippet() == null ? "" : item.snippet(),
                        new SourceRef(SourceKind.URL, item.link(), clock.instant())));
            }
            start += items.size();
        }
        return List.copyOf(results);
    }

    private List<SearchResult> searchPlaces(SearchQuery query) {
        String textQuery = query.location().map(location -> query.terms() + " in " + location).orElse(query.terms());
        PlacesResponse response = places.post()
                .uri("/v1/places:searchText")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", PLACES_FIELD_MASK)
                .body(Map.of("textQuery", textQuery, "pageSize", Math.min(query.limit(), PLACES_MAX_PAGE_SIZE)))
                .retrieve()
                .body(PlacesResponse.class);

        List<Place> found = response == null || response.places() == null ? List.of() : response.places();
        List<SearchResult> results = new ArrayList<>(found.size());
        for (Place place : found) {
            String url = place.websiteUri() != null ? place.websiteUri()
                    : place.googleMapsUri() != null ? place.googleMapsUri() : "";
            results.add(new SearchResult(
                    place.displayName() == null || place.displayName().text() == null ? "" : place.displayName().text(),
                    url,
                    place.formattedAddress() == null ? "" : place.formattedAddress(),
                    new SourceRef(SourceKind.URL, url, clock.instant()),
                    metadataFor(place)));
        }
        return List.copyOf(results);
    }

    /** Free in the same Places request: business category and phone, no LLM needed to find them. */
    private Map<String, String> metadataFor(Place place) {
        Map<String, String> metadata = new LinkedHashMap<>();
        if (place.types() != null && !place.types().isEmpty()) {
            metadata.put("category", String.join(",", place.types()));
        }
        if (place.nationalPhoneNumber() != null && !place.nationalPhoneNumber().isBlank()) {
            metadata.put("phone", place.nationalPhoneNumber());
        }
        return metadata;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record CustomSearchResponse(List<WebItem> items) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record WebItem(String title, String link, String snippet) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record PlacesResponse(List<Place> places) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Place(DisplayName displayName, String formattedAddress, String websiteUri, String googleMapsUri,
                          List<String> types, String nationalPhoneNumber) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record DisplayName(String text) {
    }
}
