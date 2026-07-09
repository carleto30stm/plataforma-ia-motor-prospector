package group.ayi.prospector.engines.scoring;

import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.Hypothesis;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import group.ayi.prospector.domain.scoring.ScoreContribution;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Scoring Engine.
 *
 * <p>Answers: "How compatible is this company with the solution?"
 *
 * <p>Turns the Reasoning Engine's hypotheses into a quantitative {@link Affinity}. It is
 * fully deterministic — no LLM — so the score can always be reconstructed. It prioritizes;
 * it never replaces the reasoning.
 */
public class ScoringEngine {

    // Points a hypothesis contributes, by confidence. A hypothesis with no evidence
    // contributes nothing: without evidence it is uncertainty, not a fact.
    private static final int POINTS_HIGH = 30;
    private static final int POINTS_MEDIUM = 18;
    private static final int POINTS_LOW = 8;

    private static final int MAX_SCORE = 100;
    private static final int PRIORITY_HIGH_THRESHOLD = 70;
    private static final int PRIORITY_MEDIUM_THRESHOLD = 40;

    public Affinity score(List<Hypothesis> hypotheses) {
        Objects.requireNonNull(hypotheses, "hypotheses");

        List<ScoreContribution> contributions = new ArrayList<>(hypotheses.size());
        int total = 0;
        int evidencedCount = 0;
        int confidenceWeightSum = 0;

        for (Hypothesis hypothesis : hypotheses) {
            int evidenceCount = hypothesis.evidence().size();
            int points = evidenceCount == 0 ? 0 : basePoints(hypothesis.confidence());
            total += points;
            contributions.add(new ScoreContribution(
                    hypothesis.statement(), hypothesis.confidence(), points, evidenceCount));

            if (evidenceCount > 0) {
                evidencedCount++;
                confidenceWeightSum += confidenceWeight(hypothesis.confidence());
            }
        }

        int score = Math.min(MAX_SCORE, total);
        return new Affinity(score, priorityFor(score), overallConfidence(evidencedCount, confidenceWeightSum), contributions);
    }

    private int basePoints(Confidence confidence) {
        return switch (confidence) {
            case HIGH -> POINTS_HIGH;
            case MEDIUM -> POINTS_MEDIUM;
            case LOW -> POINTS_LOW;
        };
    }

    private int confidenceWeight(Confidence confidence) {
        return switch (confidence) {
            case HIGH -> 3;
            case MEDIUM -> 2;
            case LOW -> 1;
        };
    }

    private Priority priorityFor(int score) {
        if (score >= PRIORITY_HIGH_THRESHOLD) {
            return Priority.HIGH;
        }
        if (score >= PRIORITY_MEDIUM_THRESHOLD) {
            return Priority.MEDIUM;
        }
        return Priority.LOW;
    }

    private Confidence overallConfidence(int evidencedCount, int confidenceWeightSum) {
        if (evidencedCount == 0) {
            return Confidence.LOW;
        }
        double average = (double) confidenceWeightSum / evidencedCount;
        if (average >= 2.5) {
            return Confidence.HIGH;
        }
        if (average >= 1.5) {
            return Confidence.MEDIUM;
        }
        return Confidence.LOW;
    }
}
