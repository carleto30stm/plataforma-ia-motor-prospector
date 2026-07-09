package group.ayi.prospector.domain.provider;

/** Generation parameters for an {@link LLMProvider} call. */
public record LlmParameters(double temperature, int maxTokens) {

    /** Deterministic-leaning parameters, preferred for extraction and reasoning. */
    public static LlmParameters deterministic() {
        return new LlmParameters(0.0, 8192);
    }
}
