package group.ayi.prospector.engines.scoring;

import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.Hypothesis;
import group.ayi.prospector.domain.research.Evidence;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pure unit test: the Scoring Engine is a deterministic POJO — same hypotheses, same score.
 */
class ScoringEngineTest {

    private final ScoringEngine engine = new ScoringEngine();

    private static Evidence evidence() {
        return new Evidence("observed", new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH));
    }

    private static Hypothesis hypothesis(Confidence confidence, int evidenceCount) {
        List<Evidence> evidence = evidenceCount == 0 ? List.of() : List.of(evidence());
        return new Hypothesis("h", confidence, evidence);
    }

    @Test
    void scoresConfidenceWeightedAndGatesUnevidencedHypotheses() {
        List<Hypothesis> hypotheses = List.of(
                hypothesis(Confidence.HIGH, 1),     // 30 pts
                hypothesis(Confidence.MEDIUM, 1),   // 18 pts
                hypothesis(Confidence.LOW, 0));     // 0 pts — no evidence

        Affinity affinity = engine.score(hypotheses);

        assertEquals(48, affinity.score());
        assertEquals(Priority.MEDIUM, affinity.priority());       // 40..69
        assertEquals(Confidence.HIGH, affinity.confidence());     // avg weight (3+2)/2 = 2.5
        assertEquals(3, affinity.contributions().size());
        assertEquals(0, affinity.contributions().get(2).points()); // the unevidenced one
    }

    @Test
    void capsAtOneHundred() {
        List<Hypothesis> strong = List.of(
                hypothesis(Confidence.HIGH, 1), hypothesis(Confidence.HIGH, 1),
                hypothesis(Confidence.HIGH, 1), hypothesis(Confidence.HIGH, 1));

        Affinity affinity = engine.score(strong);

        assertEquals(100, affinity.score());   // 120 capped
        assertEquals(Priority.HIGH, affinity.priority());
    }

    @Test
    void emptyReasoningScoresZeroWithLowConfidence() {
        Affinity affinity = engine.score(List.of());

        assertEquals(0, affinity.score());
        assertEquals(Priority.LOW, affinity.priority());
        assertEquals(Confidence.LOW, affinity.confidence());
    }
}
