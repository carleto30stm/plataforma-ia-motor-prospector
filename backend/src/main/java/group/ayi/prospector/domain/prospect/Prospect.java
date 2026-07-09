package group.ayi.prospector.domain.prospect;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;

import java.util.Objects;

/**
 * A company the user decides is worth contacting.
 *
 * <p>A decision, not a calculation. Backed by the reasoning that justifies it and the
 * affinity that supports the decision.
 */
public record Prospect(Company company, Affinity affinity, ReasoningSession reasoning, ProspectStatus status) {

    public Prospect {
        Objects.requireNonNull(company, "company");
        Objects.requireNonNull(affinity, "affinity");
        Objects.requireNonNull(reasoning, "reasoning");
        Objects.requireNonNull(status, "status");
    }
}
