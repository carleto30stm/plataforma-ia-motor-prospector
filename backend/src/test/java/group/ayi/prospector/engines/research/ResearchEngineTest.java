package group.ayi.prospector.engines.research;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit test: the Research Engine is a POJO, exercised with stub Search and LLM providers.
 */
class ResearchEngineTest {

    private final Clock clock = Clock.fixed(Instant.EPOCH, ZoneOffset.UTC);

    private static SearchResult result(String title, String snippet) {
        return new SearchResult(title, "acme.com/" + title, snippet,
                new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH));
    }

    /** Only WEB, so these tests aren't affected by Research's extra MAPS metadata lookup. */
    private static final class FixedSearchProvider implements SearchProvider {
        private final List<SearchResult> results;

        private FixedSearchProvider(List<SearchResult> results) {
            this.results = results;
        }

        @Override
        public boolean supports(SearchKind kind) {
            return kind == SearchKind.WEB;
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            return results;
        }
    }

    /** Returns different content for WEB vs. MAPS, to test how Research combines both. */
    private static final class KindAwareSearchProvider implements SearchProvider {
        @Override
        public boolean supports(SearchKind kind) {
            return true;
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            if (query.kind() == SearchKind.MAPS) {
                return List.of(new SearchResult("Acme Foods", "acme.com", "Av. Siempreviva 742",
                        new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH),
                        Map.of("category", "textile_shop", "phone", "+54 11 5555-5555")));
            }
            return List.of(result("Production", "runs three manufacturing lines"));
        }
    }

    private static final class StubLLMProvider implements LLMProvider {
        private final ResearchExtraction extraction;

        private StubLLMProvider(ResearchExtraction extraction) {
            this.extraction = extraction;
        }

        @Override
        public LlmResponse complete(LlmRequest request) {
            throw new UnsupportedOperationException("not used in this test");
        }

        @Override
        public <T> T complete(LlmRequest request, Class<T> schema) {
            return schema.cast(extraction);
        }
    }

    @Test
    void producesReportAndEvidenceBackedProfile() {
        FixedSearchProvider search = new FixedSearchProvider(List.of(
                result("Production", "runs three manufacturing lines"),
                result("Supply", "sources agricultural raw materials")));
        ResearchExtraction extraction = new ResearchExtraction(
                "A food manufacturer with in-house production.",
                List.of(
                        new AttributeExtraction("production", "Three manufacturing lines", List.of(0)),
                        new AttributeExtraction("raw materials", "Agricultural inputs", List.of(1, 7))));
        ResearchEngine engine = new ResearchEngine(search, new StubLLMProvider(extraction), clock);

        ResearchResult result = engine.research(new Company("Acme Foods", "acme.com", ""));

        // Report holds the gathered evidence and metadata.
        assertEquals(2, result.report().evidence().size());
        assertEquals("2", result.report().metadata().get("resultCount"));
        assertEquals(Instant.EPOCH, result.report().date());
        assertNotNull(result.report().summary());

        // Profile attributes resolve to the actual evidence; out-of-range index 7 is dropped.
        CompanyProfile profile = result.companyProfile();
        assertEquals("Acme Foods", profile.companyName());
        assertEquals(2, profile.attributes().size());
        assertEquals(1, profile.attributes().get(0).evidence().size());
        assertEquals(result.report().evidence().get(0), profile.attributes().get(0).evidence().get(0));
        assertEquals(1, profile.attributes().get(1).evidence().size());
    }

    @Test
    void noSearchResultsSkipsTheLlmEntirely() {
        FixedSearchProvider search = new FixedSearchProvider(List.of());
        LLMProvider throwingLLM = new LLMProvider() {
            @Override
            public LlmResponse complete(LlmRequest request) {
                throw new AssertionError("should not call the LLM with no evidence to reason about");
            }

            @Override
            public <T> T complete(LlmRequest request, Class<T> schema) {
                throw new AssertionError("should not call the LLM with no evidence to reason about");
            }
        };
        ResearchEngine engine = new ResearchEngine(search, throwingLLM, clock);

        ResearchResult result = engine.research(new Company("Ghost Co", "ghost.com", ""));

        assertEquals(0, result.report().evidence().size());
        assertEquals(0, result.companyProfile().attributes().size());
        assertNotNull(result.report().summary());
    }

    @Test
    void combinesWebEvidenceWithFreeMapsPhoneAndCategoryMetadata() {
        KindAwareSearchProvider search = new KindAwareSearchProvider();
        ResearchExtraction extraction = new ResearchExtraction("A textile shop.",
                List.of(new AttributeExtraction("phone", "+54 11 5555-5555", List.of(1))));
        ResearchEngine engine = new ResearchEngine(search, new StubLLMProvider(extraction), clock);

        ResearchResult result = engine.research(new Company("Acme Foods", "acme.com", "Av. Siempreviva 742"));

        // One WEB result, one MAPS result: both become evidence, no LLM call spent finding them.
        assertEquals(2, result.report().evidence().size());
        String mapsEvidence = result.report().evidence().get(1).content();
        assertTrue(mapsEvidence.contains("phone: +54 11 5555-5555"));
        assertTrue(mapsEvidence.contains("category: textile_shop"));

        // The LLM can still cite that evidence like any other.
        assertEquals(1, result.companyProfile().attributes().get(0).evidence().size());
    }
}
