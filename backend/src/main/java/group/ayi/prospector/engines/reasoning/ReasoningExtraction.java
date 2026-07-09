package group.ayi.prospector.engines.reasoning;

import java.util.List;

/**
 * Structured shape the Reasoning Engine asks the {@code LLMProvider} to produce.
 * Application-layer DTO, mapped into a domain {@code ReasoningSession}.
 */
public record ReasoningExtraction(List<HypothesisExtraction> hypotheses, String explanation) {
}
