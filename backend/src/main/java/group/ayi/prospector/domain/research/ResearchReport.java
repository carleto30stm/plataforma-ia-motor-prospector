package group.ayi.prospector.domain.research;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The artifact the Research Engine produces when investigating a company.
 *
 * <p>Research delivers more than evidence: it delivers a report that contains and gives
 * origin to the {@link Evidence}. The {@code CompanyProfile} is derived from it.
 */
public record ResearchReport(
        String companyName,
        String summary,
        Map<String, String> metadata,
        List<String> sources,
        Instant date,
        String content,
        List<Evidence> evidence) {

    public ResearchReport {
        Objects.requireNonNull(companyName, "companyName");
        Objects.requireNonNull(summary, "summary");
        Objects.requireNonNull(date, "date");
        Objects.requireNonNull(content, "content");
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
        sources = List.copyOf(sources == null ? List.of() : sources);
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }
}
