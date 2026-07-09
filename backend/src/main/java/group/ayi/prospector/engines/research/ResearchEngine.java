package group.ayi.prospector.engines.research;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyAttribute;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmParameters;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.research.Evidence;
import group.ayi.prospector.domain.research.ResearchReport;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Research Engine.
 *
 * <p>Answers: "What do we really know about this company?"
 *
 * <p>Gathers public information about a {@link Company} through a {@link SearchProvider},
 * turns it into {@link Evidence} inside a {@link ResearchReport}, and derives a
 * {@link CompanyProfile} of evidence-backed attributes via the {@link LLMProvider}.
 * Plain Java, no framework dependency.
 */
public class ResearchEngine {

    private static final int DEFAULT_LIMIT = 20;

    private static final String INSTRUCTIONS = """
            You are given information gathered about a specific company.
            Extract a structured profile: a list of attributes, each with a name and a value,
            describing what the company does — e.g. products, production, raw materials,
            processes, distributors, employees, certifications, phone number, social media
            profiles (e.g. Instagram, Facebook, LinkedIn), or any other relevant trait.
            For each attribute, cite the indices of the evidence that supports it (the numbers
            in brackets). Only include attributes supported by the provided evidence. Also write
            a short summary. Base everything only on the provided information; do not invent facts.""";

    private final SearchProvider searchProvider;
    private final LLMProvider llm;
    private final Clock clock;

    public ResearchEngine(SearchProvider searchProvider, LLMProvider llm, Clock clock) {
        this.searchProvider = Objects.requireNonNull(searchProvider, "searchProvider");
        this.llm = Objects.requireNonNull(llm, "llm");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public ResearchResult research(Company company) {
        Objects.requireNonNull(company, "company");

        List<SearchResult> results = new ArrayList<>(searchProvider.search(new SearchQuery(
                SearchKind.WEB, (company.name() + " " + company.website()).trim(), Optional.empty(), DEFAULT_LIMIT)));
        if (searchProvider.supports(SearchKind.MAPS)) {
            // Cheap, non-LLM extra: phone number and business category travel free in a
            // Maps/Places lookup (see SearchResult.metadata in contracts.md).
            String mapsTerms = company.location().isBlank() ? company.name() : company.name() + " " + company.location();
            results.addAll(searchProvider.search(new SearchQuery(SearchKind.MAPS, mapsTerms, Optional.empty(), 1)));
        }

        List<Evidence> evidence = results.stream().map(this::toEvidence).toList();

        // Nothing to reason about: skip the LLM call rather than paying for it on an empty
        // prompt. Reported the same way a Hypothesis with no evidence is (uncertainty, not fact).
        if (evidence.isEmpty()) {
            ResearchReport emptyReport = new ResearchReport(
                    company.name(), "No se encontró información pública sobre esta empresa.",
                    Map.of("resultCount", "0"), List.of(), clock.instant(), "", List.of());
            return new ResearchResult(emptyReport, new CompanyProfile(company.name(), List.of()));
        }

        String content = results.stream()
                .map(result -> result.title() + ": " + result.snippet())
                .collect(Collectors.joining("\n"));

        ResearchExtraction extraction = llm.complete(buildRequest(company, evidence), ResearchExtraction.class);

        ResearchReport report = new ResearchReport(
                company.name(),
                extraction.summary() == null ? "" : extraction.summary(),
                Map.of("resultCount", String.valueOf(results.size())),
                results.stream().map(result -> result.source().ref()).distinct().toList(),
                clock.instant(),
                content,
                evidence);

        return new ResearchResult(report, toProfile(company, extraction, evidence));
    }

    private LlmRequest buildRequest(Company company, List<Evidence> evidence) {
        return new LlmRequest(INSTRUCTIONS, List.of(ContextBlock.of(render(company, evidence))), LlmParameters.deterministic());
    }

    private String render(Company company, List<Evidence> evidence) {
        StringBuilder builder = new StringBuilder("Company: ").append(company.name());
        if (!company.website().isBlank()) {
            builder.append(" (").append(company.website()).append(")");
        }
        builder.append("\n\nEvidence (cite by index):\n");
        for (int i = 0; i < evidence.size(); i++) {
            builder.append("[").append(i).append("] ").append(evidence.get(i).content()).append("\n");
        }
        return builder.toString();
    }

    private Evidence toEvidence(SearchResult result) {
        String content = result.title() + " — " + result.snippet();
        if (!result.metadata().isEmpty()) {
            String extras = result.metadata().entrySet().stream()
                    .map(entry -> entry.getKey() + ": " + entry.getValue())
                    .collect(Collectors.joining(", "));
            content += " [" + extras + "]";
        }
        return new Evidence(content, result.source());
    }

    private CompanyProfile toProfile(Company company, ResearchExtraction extraction, List<Evidence> evidence) {
        List<AttributeExtraction> raw = extraction.attributes() == null ? List.of() : extraction.attributes();
        List<CompanyAttribute> attributes = new ArrayList<>(raw.size());
        for (AttributeExtraction attribute : raw) {
            attributes.add(new CompanyAttribute(attribute.name(), attribute.value(), resolve(attribute.evidenceIndices(), evidence)));
        }
        return new CompanyProfile(company.name(), attributes);
    }

    private List<Evidence> resolve(List<Integer> indices, List<Evidence> evidence) {
        if (indices == null) {
            return List.of();
        }
        List<Evidence> resolved = new ArrayList<>();
        for (Integer index : indices) {
            if (index != null && index >= 0 && index < evidence.size()) {
                resolved.add(evidence.get(index));
            }
        }
        return resolved;
    }
}
