package group.ayi.prospector.domain.provider;

/**
 * Provider interface (port): reasoning and language generation.
 *
 * <p>Belongs to the domain. The concrete model (Claude, GPT, Gemini, Llama, ...) is hidden
 * behind this interface and is replaceable without touching the domain. See docs/contracts.md.
 */
public interface LLMProvider {

    /** Free-text completion. */
    LlmResponse complete(LlmRequest request);

    /**
     * Structured completion: the model is asked to produce an instance of {@code schema},
     * which the implementation validates before returning. The application never trusts an
     * unvalidated output.
     */
    <T> T complete(LlmRequest request, Class<T> schema);
}
