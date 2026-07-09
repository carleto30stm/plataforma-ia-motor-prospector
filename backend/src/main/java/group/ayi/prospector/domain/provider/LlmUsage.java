package group.ayi.prospector.domain.provider;

/** Token usage of an {@link LLMProvider} call. Kept for measurability. */
public record LlmUsage(int inputTokens, int outputTokens) {
}
