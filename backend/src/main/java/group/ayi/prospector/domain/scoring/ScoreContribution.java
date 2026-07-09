package group.ayi.prospector.domain.scoring;

import group.ayi.prospector.domain.reasoning.Confidence;

import java.util.Objects;

/**
 * One line of the affinity justification: how many points a hypothesis contributed and why.
 *
 * <p>Makes the score reconstructable — never a black box.
 */
public record ScoreContribution(String hypothesis, Confidence confidence, int points, int evidenceCount) {

    public ScoreContribution {
        Objects.requireNonNull(hypothesis, "hypothesis");
        Objects.requireNonNull(confidence, "confidence");
    }
}
