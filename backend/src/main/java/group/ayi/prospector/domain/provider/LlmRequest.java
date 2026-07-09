package group.ayi.prospector.domain.provider;

import java.util.List;
import java.util.Objects;

/**
 * A request to an {@link LLMProvider}.
 *
 * <p>{@code instructions} guide the reasoning; they never encode business rules.
 * {@code context} carries the knowledge and evidence the model may use.
 */
public record LlmRequest(String instructions, List<ContextBlock> context, LlmParameters parameters) {

    public LlmRequest {
        Objects.requireNonNull(instructions, "instructions");
        Objects.requireNonNull(parameters, "parameters");
        context = List.copyOf(context == null ? List.of() : context);
    }
}
