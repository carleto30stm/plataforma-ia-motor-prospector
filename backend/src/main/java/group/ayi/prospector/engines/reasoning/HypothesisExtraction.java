package group.ayi.prospector.engines.reasoning;

import java.util.List;

/**
 * A hypothesis as returned by the LLM. Application-layer DTO. {@code evidenceIndices}
 * point into the enumerated company evidence so the engine can resolve real Evidence.
 */
public record HypothesisExtraction(String statement, String confidence, List<Integer> evidenceIndices) {
}
