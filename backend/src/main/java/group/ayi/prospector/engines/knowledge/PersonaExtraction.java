package group.ayi.prospector.engines.knowledge;

/**
 * Buyer persona as returned by the LLM extraction. Application-layer DTO; the engine
 * maps it into the domain {@code BuyerPersona}.
 */
public record PersonaExtraction(String role, String description) {
}
