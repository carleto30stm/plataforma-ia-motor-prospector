package group.ayi.prospector.infrastructure.provider;

import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LlmParameters;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.provider.ProviderError;
import group.ayi.prospector.engines.knowledge.IcpExtraction;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/**
 * Unit test for the Gemini adapter, with a mocked HTTP server standing in for the API.
 */
class GeminiLLMProviderTest {

    private record Harness(GeminiLLMProvider provider, MockRestServiceServer server) {
    }

    private Harness harness() {
        RestClient.Builder builder = RestClient.builder().baseUrl("https://generativelanguage.googleapis.com");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        // backoff 0: the retry-on-429 tests must not sleep.
        return new Harness(new GeminiLLMProvider(builder.build(), "test-key", "gemini-2.5-flash", 0), server);
    }

    private static LlmRequest request() {
        return new LlmRequest("Extract the ICP.",
                List.of(ContextBlock.of("We sell an MES for food factories.")),
                LlmParameters.deterministic());
    }

    @Test
    void freeTextCompleteRendersContextAndParsesUsage() {
        Harness h = harness();
        h.server().expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-key"))
                .andExpect(method(POST))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("We sell an MES for food factories.")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"It sells an MES."}]}}],
                         "usageMetadata":{"promptTokenCount":12,"candidatesTokenCount":5}}
                        """, MediaType.APPLICATION_JSON));

        LlmResponse response = h.provider().complete(request());

        assertEquals("It sells an MES.", response.content());
        assertEquals(12, response.usage().inputTokens());
        assertEquals(5, response.usage().outputTokens());
        h.server().verify();
    }

    @Test
    void structuredCompleteSendsSchemaAndParsesValidatedObject() {
        Harness h = harness();
        h.server().expect(requestTo("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=test-key"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"responseSchema\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"industries\"")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":
                          "{\\"industries\\":[\\"Food Manufacturing\\"],\\"buyerPersonas\\":[],\\"pains\\":[],\\"affinitySignals\\":[],\\"targetLocations\\":[\\"Argentina\\"],\\"minEmployees\\":2,\\"maxEmployees\\":18}"
                        }]}}]}
                        """, MediaType.APPLICATION_JSON));

        IcpExtraction extraction = h.provider().complete(request(), IcpExtraction.class);

        assertEquals(List.of("Food Manufacturing"), extraction.industries());
        assertEquals(2, extraction.minEmployees());
        assertEquals(18, extraction.maxEmployees());
        h.server().verify();
    }

    @Test
    void rateLimitIsRetriedAndExhaustionBecomesRetryableProviderError() {
        Harness h = harness();
        h.server().expect(org.springframework.test.web.client.ExpectedCount.times(4),
                        requestTo(org.hamcrest.Matchers.containsString("generateContent")))
                .andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));

        ProviderError error = assertThrows(ProviderError.class, () -> h.provider().complete(request()));
        assertEquals(ProviderError.Code.RATE_LIMIT, error.code());
        assertTrue(error.retryable());
        h.server().verify();
    }

    @Test
    void rateLimitIsRetriedUntilSuccess() {
        Harness h = harness();
        h.server().expect(requestTo(org.hamcrest.Matchers.containsString("generateContent")))
                .andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));
        h.server().expect(requestTo(org.hamcrest.Matchers.containsString("generateContent")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"It sells an MES."}]}}]}
                        """, MediaType.APPLICATION_JSON));

        assertEquals("It sells an MES.", h.provider().complete(request()).content());
        h.server().verify();
    }

    @Test
    void serverErrorBecomesUnavailableProviderError() {
        Harness h = harness();
        h.server().expect(requestTo(org.hamcrest.Matchers.containsString("generateContent")))
                .andRespond(withServerError());

        ProviderError error = assertThrows(ProviderError.class, () -> h.provider().complete(request()));
        assertEquals(ProviderError.Code.UNAVAILABLE, error.code());
        assertTrue(error.retryable());
    }

    @Test
    void malformedStructuredContentBecomesNonRetryableProviderError() {
        Harness h = harness();
        h.server().expect(requestTo(org.hamcrest.Matchers.containsString("generateContent")))
                .andRespond(withSuccess("""
                        {"candidates":[{"content":{"parts":[{"text":"not json"}]}}]}
                        """, MediaType.APPLICATION_JSON));

        ProviderError error = assertThrows(ProviderError.class,
                () -> h.provider().complete(request(), IcpExtraction.class));
        assertEquals(ProviderError.Code.UNKNOWN, error.code());
        assertTrue(!error.retryable());
    }
}
