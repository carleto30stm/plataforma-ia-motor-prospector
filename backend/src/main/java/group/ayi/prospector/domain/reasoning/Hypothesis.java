package group.ayi.prospector.domain.reasoning;

import group.ayi.prospector.domain.research.Evidence;

import java.util.List;
import java.util.Objects;

/**
 * A conclusion the system draws about a company's compatibility, with its confidence and
 * the evidence that supports it.
 *
 * <p>A hypothesis with no evidence is uncertainty, not fact.
 */
public record Hypothesis(String statement, Confidence confidence, List<Evidence> evidence) {

    public Hypothesis {
        Objects.requireNonNull(statement, "statement");
        Objects.requireNonNull(confidence, "confidence");
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }
}
