package group.ayi.prospector.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.engines.knowledge.IcpExtraction;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP round-trip for the choose-before-paying flow: /discover returns the ICP and the
 * candidates; /prospects/evaluate takes the user's selection back. Proves the JSON
 * (de)serialization of both payloads, not just the pipeline logic.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ProspectingFlowTest {

    @TestConfiguration
    static class StubLlmConfiguration {
        @Bean
        @Primary
        LLMProvider llmProvider() {
            return new LLMProvider() {
                @Override
                public LlmResponse complete(LlmRequest request) {
                    throw new UnsupportedOperationException("not used");
                }

                @Override
                @SuppressWarnings("unchecked")
                public <T> T complete(LlmRequest request, Class<T> schema) {
                    return (T) new IcpExtraction(List.of("Paint Manufacturing"),
                            List.of(), List.of(), List.of(), List.of("Argentina"), 2, 18);
                }
            };
        }
    }

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void discoverThenEvaluateTheChosenCompaniesOverHttp() throws Exception {
        String documents = """
                {"documents":[{"type":"MARKDOWN","name":"pitch.md","content":"We sell an MES for small factories."}]}""";

        String discover = mvc.perform(post("/api/workspaces/ws-http/discover")
                        .contentType(MediaType.APPLICATION_JSON).content(documents))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idealCustomerProfile.targetIndustries[0].name").value("Paint Manufacturing"))
                .andExpect(jsonPath("$.candidates").isArray())
                .andReturn().getResponse().getContentAsString();

        // The user picks a company (the stub search finds none; the selection is theirs anyway).
        JsonNode icp = mapper.readTree(discover).get("idealCustomerProfile");
        String evaluate = """
                {"idealCustomerProfile": %s,
                 "companies": [{"name": "Acme Foods", "website": "acme.com", "location": "Argentina"}]}""".formatted(icp);

        mvc.perform(post("/api/workspaces/ws-http/prospects/evaluate")
                        .contentType(MediaType.APPLICATION_JSON).content(evaluate))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.result.assessments.length()").value(1))
                .andExpect(jsonPath("$.result.assessments[0].company.name").value("Acme Foods"));
    }

    @Test
    void evaluateWithoutSelectionIsRejected() throws Exception {
        mvc.perform(post("/api/workspaces/ws-http/prospects/evaluate")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"companies\":[]}"))
                .andExpect(status().isBadRequest());
    }
}
