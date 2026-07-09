package group.ayi.prospector.engines.research;

import java.util.List;

/**
 * A company attribute as returned by the LLM. Application-layer DTO. {@code evidenceIndices}
 * point into the enumerated evidence so the engine can resolve real Evidence.
 */
public record AttributeExtraction(String name, String value, List<Integer> evidenceIndices) {
}
