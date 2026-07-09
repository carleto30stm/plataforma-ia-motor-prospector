package group.ayi.prospector.engines.discovery;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit test: the Discovery Engine is a POJO, exercised with a stub SearchProvider.
 */
class DiscoveryEngineTest {

    private static SearchResult result(String title, String url) {
        return new SearchResult(title, url, "snippet",
                new SourceRef(SourceKind.URL, url, Instant.EPOCH));
    }

    private static IdealCustomerProfile icp() {
        return new IdealCustomerProfile(
                List.of(new Industry("Food Manufacturing")),
                List.of(), List.of(), List.of());
    }

    private static IdealCustomerProfile icpWithLocation() {
        return new IdealCustomerProfile(
                List.of(new Industry("Food Manufacturing")),
                List.of(), List.of(), List.of(),
                List.of("Argentina"), java.util.Optional.empty());
    }

    private static final class StubSearchProvider implements SearchProvider {
        private final boolean supportsMaps;
        private final List<SearchResult> results;
        private final AtomicReference<SearchQuery> lastQuery = new AtomicReference<>();

        private StubSearchProvider(boolean supportsMaps, List<SearchResult> results) {
            this.supportsMaps = supportsMaps;
            this.results = results;
        }

        @Override
        public boolean supports(SearchKind kind) {
            return kind == SearchKind.WEB || (supportsMaps && kind == SearchKind.MAPS);
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            lastQuery.set(query);
            return results;
        }
    }

    @Test
    void mapsResultsToCompaniesAndDedupesByWebsite() {
        StubSearchProvider stub = new StubSearchProvider(false, List.of(
                result("Acme Foods", "acme.com"),
                result("Beta Foods", "beta.com"),
                result("Acme Foods (duplicate)", "acme.com")));
        DiscoveryEngine engine = new DiscoveryEngine(stub);

        List<Company> companies = engine.discover(icp());

        assertEquals(2, companies.size());
        assertEquals("Acme Foods", companies.get(0).name());
        assertEquals("acme.com", companies.get(0).website());
        assertEquals("beta.com", companies.get(1).website());
        // Web results carry no structured location.
        assertEquals("", companies.get(0).location());
    }

    @Test
    void derivesSearchTermsFromTheProfileIndustries() {
        StubSearchProvider stub = new StubSearchProvider(false, List.of());
        DiscoveryEngine engine = new DiscoveryEngine(stub);

        engine.discover(icp());

        assertEquals(SearchKind.WEB, stub.lastQuery.get().kind());
        assertTrue(stub.lastQuery.get().terms().contains("Food Manufacturing"));
    }

    @Test
    void prefersMapsAndUsesTheProfileLocationWhenSupported() {
        StubSearchProvider stub = new StubSearchProvider(true, List.of(
                result("Acme Foods", "acme.com")));
        DiscoveryEngine engine = new DiscoveryEngine(stub);

        List<Company> companies = engine.discover(icpWithLocation());

        assertEquals(SearchKind.MAPS, stub.lastQuery.get().kind());
        assertEquals("Argentina", stub.lastQuery.get().location().orElseThrow());
        // Maps providers put the structured address in the snippet -> Company.location.
        assertEquals("snippet", companies.get(0).location());
    }
}
