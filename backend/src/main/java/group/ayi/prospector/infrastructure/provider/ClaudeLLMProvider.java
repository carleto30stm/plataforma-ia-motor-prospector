package group.ayi.prospector.infrastructure.provider;

import com.anthropic.client.AnthropicClient;
import com.anthropic.errors.AnthropicException;
import com.anthropic.errors.AnthropicIoException;
import com.anthropic.errors.RateLimitException;
import com.anthropic.models.messages.Message;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.OutputConfig;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.ThinkingConfigAdaptive;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.provider.LlmUsage;
import group.ayi.prospector.domain.provider.ProviderError;

import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * {@link LLMProvider} backed by Anthropic's Claude, via the official SDK.
 *
 * <p>Lives in infrastructure. No Anthropic SDK type crosses into the domain: it maps a
 * domain {@link LlmRequest} to an API call and returns domain types (or a validated
 * structured object). The concrete model is an implementation detail and replaceable.
 *
 * <p>Wired by {@code LlmConfiguration}, the fallback when no other {@code LLMProvider} is
 * selected — never {@code @Component}-scanned directly, so a second implementation
 * (e.g. {@code GeminiLLMProvider}) can be chosen instead without a bean conflict.
 */
public class ClaudeLLMProvider implements LLMProvider {

    private static final String PROVIDER = "anthropic";
    private static final String MODEL = "claude-opus-4-8";

    private final AnthropicClient client;

    public ClaudeLLMProvider(AnthropicClient client) {
        this.client = client;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(request.parameters().maxTokens())
                .thinking(ThinkingConfigAdaptive.builder().build())
                .outputConfig(OutputConfig.builder().effort(OutputConfig.Effort.HIGH).build())
                .system(request.instructions())
                .addUserMessage(renderContext(request.context()))
                .build();

        Message message = call(() -> client.messages().create(params));

        String text = message.content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .collect(Collectors.joining("\n"));

        LlmUsage usage = new LlmUsage(
                (int) message.usage().inputTokens(),
                (int) message.usage().outputTokens());

        return new LlmResponse(text, usage, Optional.empty());
    }

    @Override
    public <T> T complete(LlmRequest request, Class<T> schema) {
        StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                .model(MODEL)
                .maxTokens(request.parameters().maxTokens())
                .thinking(ThinkingConfigAdaptive.builder().build())
                .system(request.instructions())
                .addUserMessage(renderContext(request.context()))
                .outputConfig(schema)
                .build();

        return call(() -> client.messages().create(params)).content().stream()
                .flatMap(block -> block.text().stream())
                .map(block -> block.text())
                .findFirst()
                .orElseThrow(() -> new ProviderError(
                        PROVIDER, ProviderError.Code.UNKNOWN, false,
                        "The model returned no structured content", null));
    }

    private String renderContext(List<ContextBlock> blocks) {
        if (blocks.isEmpty()) {
            return "(no source knowledge was provided)";
        }
        return blocks.stream()
                .map(block -> block.source()
                        .map(source -> "Source: " + source.ref() + "\n")
                        .orElse("") + block.content())
                .collect(Collectors.joining("\n\n---\n\n"));
    }

    private <R> R call(Supplier<R> operation) {
        try {
            return operation.get();
        } catch (RateLimitException e) {
            throw new ProviderError(PROVIDER, ProviderError.Code.RATE_LIMIT, true, e.getMessage(), e);
        } catch (AnthropicIoException e) {
            throw new ProviderError(PROVIDER, ProviderError.Code.UNAVAILABLE, true, e.getMessage(), e);
        } catch (AnthropicException e) {
            // Base of every SDK error (service errors included, e.g. "credit balance is too
            // low"): nothing from the SDK may escape as-is, or it bypasses the pipeline's
            // per-company recovery and turns into a 500 that loses the whole run.
            throw new ProviderError(PROVIDER, ProviderError.Code.UNKNOWN, false, e.getMessage(), e);
        }
    }
}
