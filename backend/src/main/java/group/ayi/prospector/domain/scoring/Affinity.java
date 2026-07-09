package group.ayi.prospector.domain.scoring;

import group.ayi.prospector.domain.reasoning.Confidence;

import java.util.List;
import java.util.Objects;

/**
 * The estimated compatibility between a company and the product.
 *
 * <p>A calculation, not a decision. Fully reconstructable: every point is backed by the
 * {@link ScoreContribution} list.
 */
public record Affinity(int score, Priority priority, Confidence confidence, List<ScoreContribution> contributions) {

    public Affinity {
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(confidence, "confidence");
        contributions = List.copyOf(contributions == null ? List.of() : contributions);
    }
}
