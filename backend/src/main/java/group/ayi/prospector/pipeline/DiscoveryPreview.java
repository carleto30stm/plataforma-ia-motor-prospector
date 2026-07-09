package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;

import java.util.List;
import java.util.Objects;

/**
 * The result of the cheap half of the pipeline: what we understood (ICP) and which companies
 * the search found. Nothing has been investigated or scored yet — the user chooses which
 * candidates are worth paying LLM calls for before {@code evaluate} runs.
 */
public record DiscoveryPreview(IdealCustomerProfile idealCustomerProfile, List<Company> candidates) {

    public DiscoveryPreview {
        Objects.requireNonNull(idealCustomerProfile, "idealCustomerProfile");
        candidates = List.copyOf(candidates == null ? List.of() : candidates);
    }
}
