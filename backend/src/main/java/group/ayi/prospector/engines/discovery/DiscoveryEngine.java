package group.ayi.prospector.engines.discovery;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Discovery Engine.
 *
 * <p>Answers: "Which companies could need this product?"
 *
 * <p>Builds an initial set of candidate {@link Company} from the {@link IdealCustomerProfile}
 * via a {@link SearchProvider}. It does not decide whether a company is a good prospect —
 * that is Reasoning and Scoring. Plain Java, no framework dependency.
 */
public class DiscoveryEngine {

    private static final int DEFAULT_LIMIT = 20;

    private final SearchProvider searchProvider;

    public DiscoveryEngine(SearchProvider searchProvider) {
        this.searchProvider = Objects.requireNonNull(searchProvider, "searchProvider");
    }

    public List<Company> discover(IdealCustomerProfile idealCustomerProfile) {
        Objects.requireNonNull(idealCustomerProfile, "idealCustomerProfile");

        // Maps sources find small local companies (often without an indexed website) and
        // carry a structured location; prefer them when the provider supports MAPS.
        SearchKind kind = searchProvider.supports(SearchKind.MAPS) ? SearchKind.MAPS : SearchKind.WEB;
        Optional<String> location = idealCustomerProfile.targetLocations().stream().findFirst();

        // Deduplicate by website, preserving discovery order.
        Map<String, Company> unique = new LinkedHashMap<>();
        for (String terms : buildQueries(idealCustomerProfile, kind)) {
            for (SearchResult result : searchProvider.search(new SearchQuery(kind, terms, location, DEFAULT_LIMIT))) {
                Company company = toCompany(result, kind);
                unique.putIfAbsent(company.website(), company);
            }
        }
        return List.copyOf(unique.values());
    }

    /** One query per target industry; web queries add "companies" to steer the search. */
    private List<String> buildQueries(IdealCustomerProfile icp, SearchKind kind) {
        List<String> industries = icp.targetIndustries().stream().map(Industry::name).toList();
        if (industries.isEmpty()) {
            return List.of("companies");
        }
        return kind == SearchKind.MAPS
                ? industries
                : industries.stream().map(name -> name + " companies").toList();
    }

    private Company toCompany(SearchResult result, SearchKind kind) {
        // Maps providers put the structured address in the snippet.
        String location = kind == SearchKind.MAPS ? result.snippet() : "";
        return new Company(result.title(), result.url(), location);
    }
}
