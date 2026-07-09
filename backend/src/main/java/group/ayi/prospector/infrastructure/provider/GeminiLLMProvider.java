package group.ayi.prospector.infrastructure.provider;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.provider.LlmUsage;
import group.ayi.prospector.domain.provider.ProviderError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * {@link LLMProvider} backed by Google's Gemini, via its REST API directly (no SDK
 * dependency, consistent with {@code GoogleSearchProvider}).
 *
 * <p>Lives in infrastructure. No Gemini type crosses into the domain: it maps a domain
 * {@link LlmRequest} to an API call and returns domain types (or a validated structured
 * object). The concrete model is an implementation detail and replaceable.
 */
public class GeminiLLMProvider implements LLMProvider {

    private static final Logger log = LoggerFactory.getLogger(GeminiLLMProvider.class);

    private static final String PROVIDER = "gemini";
    private static final int MAX_ATTEMPTS = 4;

    private final RestClient client;
    private final String apiKey;
    private final String model;
    private final long backoffMillis;
    private final ObjectMapper mapper = new ObjectMapper();

    public GeminiLLMProvider(RestClient client, String apiKey, String model) {
        this(client, apiKey, model, 10_000);
    }

    GeminiLLMProvider(RestClient client, String apiKey, String model, long backoffMillis) {
        this.client = Objects.requireNonNull(client, "client");
        this.apiKey = apiKey == null ? "" : apiKey;
        this.model = Objects.requireNonNull(model, "model");
        this.backoffMillis = backoffMillis;
    }

    @Override
    public LlmResponse complete(LlmRequest request) {
        GenerateContentResponse response = call(request, null);
        return new LlmResponse(text(response), usage(response), Optional.empty());
    }

    @Override
    public <T> T complete(LlmRequest request, Class<T> schema) {
        GenerateContentResponse response = call(request, GeminiSchema.of(schema));
        String text = text(response);
        try {
            return mapper.readValue(text, schema);
        } catch (Exception e) {
            throw new ProviderError(PROVIDER, ProviderError.Code.UNKNOWN, false,
                    "The model returned content that does not match the requested schema", e);
        }
    }

    private GenerateContentResponse call(LlmRequest request, Map<String, Object> responseSchema) {
        Map<String, Object> generationConfig = new LinkedHashMap<>();
        generationConfig.put("temperature", request.parameters().temperature());
        generationConfig.put("maxOutputTokens", request.parameters().maxTokens());
        if (responseSchema != null) {
            generationConfig.put("responseMimeType", "application/json");
            generationConfig.put("responseSchema", responseSchema);
        }
        Map<String, Object> body = Map.of(
                "system_instruction", Map.of("parts", List.of(Map.of("text", request.instructions()))),
                "contents", List.of(Map.of("role", "user",
                        "parts", List.of(Map.of("text", renderContext(request.context()))))),
                "generationConfig", generationConfig);

        for (int attempt = 1; ; attempt++) {
            try {
                GenerateContentResponse response = client.post()
                        .uri(uri -> uri.path("/v1beta/models/{model}:generateContent").queryParam("key", apiKey).build(model))
                        .body(body)
                        .retrieve()
                        .body(GenerateContentResponse.class);
                return response == null ? new GenerateContentResponse(List.of(), null) : response;
            } catch (RestClientResponseException e) {
                boolean rateLimited = e.getStatusCode().value() == HttpStatus.TOO_MANY_REQUESTS.value();
                if (rateLimited && attempt < MAX_ATTEMPTS) {
                    // ponytail: free-tier 429s are per-minute windows; waiting them out
                    // (10+20+30s ≈ a full window) completes the run instead of failing it.
                    // A daily-quota 429 exhausts the retries and still surfaces as RATE_LIMIT.
                    long wait = attempt * backoffMillis;
                    log.warn("Gemini rate limit (intento {}/{}), esperando {} ms", attempt, MAX_ATTEMPTS, wait);
                    sleep(wait);
                    continue;
                }
                throw new ProviderError(PROVIDER,
                        rateLimited ? ProviderError.Code.RATE_LIMIT : ProviderError.Code.UNAVAILABLE,
                        rateLimited || e.getStatusCode().is5xxServerError(), e.getMessage(), e);
            } catch (RestClientException e) {
                throw new ProviderError(PROVIDER, ProviderError.Code.UNAVAILABLE, true, e.getMessage(), e);
            }
        }
    }

    private void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProviderError(PROVIDER, ProviderError.Code.UNKNOWN, false,
                    "Interrupted while waiting out a rate limit", e);
        }
    }

    private String text(GenerateContentResponse response) {
        return response.candidates().stream()
                .findFirst()
                .map(Candidate::content)
                .map(Content::parts)
                .orElse(List.of())
                .stream()
                .map(Part::text)
                .filter(Objects::nonNull)
                .collect(Collectors.joining("\n"));
    }

    private LlmUsage usage(GenerateContentResponse response) {
        UsageMetadata usage = response.usageMetadata();
        if (usage == null) {
            return new LlmUsage(0, 0);
        }
        int input = usage.promptTokenCount() == null ? 0 : usage.promptTokenCount();
        int output = usage.candidatesTokenCount() == null ? 0 : usage.candidatesTokenCount();
        return new LlmUsage(input, output);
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

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record GenerateContentResponse(List<Candidate> candidates, UsageMetadata usageMetadata) {
        private GenerateContentResponse {
            candidates = candidates == null ? List.of() : candidates;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Candidate(Content content) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Content(List<Part> parts) {
        private Content {
            parts = parts == null ? List.of() : parts;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record Part(String text) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record UsageMetadata(Integer promptTokenCount, Integer candidatesTokenCount) {
    }
}
