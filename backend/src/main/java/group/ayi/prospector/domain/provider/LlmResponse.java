package group.ayi.prospector.domain.provider;

import java.util.Optional;

/** Free-text response of an {@link LLMProvider} call. */
public record LlmResponse(String content, LlmUsage usage, Optional<Double> confidence) {

    public LlmResponse {
        confidence = confidence == null ? Optional.empty() : confidence;
    }
}
