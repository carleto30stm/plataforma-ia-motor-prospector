package group.ayi.prospector.infrastructure.config;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.infrastructure.provider.ClaudeLLMProvider;
import group.ayi.prospector.infrastructure.provider.GeminiLLMProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/**
 * Chooses the {@link LLMProvider}, by {@code prospector.llm.provider}:
 *
 * <ul>
 *   <li>{@code gemini} → Gemini over its REST API ({@code prospector.llm.gemini.api-key})</li>
 *   <li>anything else (default) → Claude, via the Anthropic SDK ({@code prospector.llm.api-key})</li>
 * </ul>
 *
 * <p>With no key for the selected provider, the context still starts and calls fail at
 * runtime (so the rest of the platform, e.g. Ingestion, works without a key).
 */
@Configuration
public class LlmConfiguration {

    @Bean
    @ConditionalOnProperty(name = "prospector.llm.provider", havingValue = "gemini")
    public LLMProvider geminiLLMProvider(
            @Value("${prospector.llm.gemini.api-key:}") String apiKey,
            @Value("${prospector.llm.gemini.model:gemini-2.5-flash}") String model) {
        RestClient client = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com").build();
        return new GeminiLLMProvider(client, apiKey, model);
    }

    @Bean
    @ConditionalOnMissingBean(LLMProvider.class)
    public LLMProvider claudeLLMProvider(@Value("${prospector.llm.api-key:}") String apiKey) {
        AnthropicClient client = AnthropicOkHttpClient.builder().apiKey(apiKey).build();
        return new ClaudeLLMProvider(client);
    }
}
