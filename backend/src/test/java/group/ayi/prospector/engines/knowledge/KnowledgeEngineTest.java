package group.ayi.prospector.engines.knowledge;

import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Pure unit test: the Knowledge Engine is a POJO, exercised with a stub LLMProvider.
 */
class KnowledgeEngineTest {

    private static KnowledgeBase knowledgeBaseWith(String text) {
        return new KnowledgeBase("ws-1", List.of(
                new ParsedDocument(text, List.of(), new SourceRef(SourceKind.UPLOAD, "doc.md", Instant.EPOCH))));
    }

    /** Stub that returns a preset extraction and captures the request it received. */
    private static final class StubLLMProvider implements LLMProvider {
        private final IcpExtraction extraction;
        private final AtomicReference<LlmRequest> lastRequest = new AtomicReference<>();

        private StubLLMProvider(IcpExtraction extraction) {
            this.extraction = extraction;
        }

        @Override
        public LlmResponse complete(LlmRequest request) {
            throw new UnsupportedOperationException("not used in this test");
        }

        @Override
        public <T> T complete(LlmRequest request, Class<T> schema) {
            lastRequest.set(request);
            return schema.cast(extraction);
        }
    }

    @Test
    void buildsIdealCustomerProfileFromExtraction() {
        IcpExtraction extraction = new IcpExtraction(
                List.of("Manufacturing"),
                List.of(new PersonaExtraction("Operations Manager", "owns production efficiency")),
                List.of("Lack of production traceability"),
                List.of("has an industrial plant", "talks about production"),
                List.of("Argentina"),
                2, 18);
        KnowledgeEngine engine = new KnowledgeEngine(new StubLLMProvider(extraction));

        IdealCustomerProfile icp = engine.understand(knowledgeBaseWith("We sell an MES for factories"));

        assertEquals("Manufacturing", icp.targetIndustries().get(0).name());
        assertEquals("Operations Manager", icp.buyerPersonas().get(0).role());
        assertEquals("Lack of production traceability", icp.painsAddressed().get(0).description());
        assertEquals(2, icp.affinitySignals().size());
        assertEquals(List.of("Argentina"), icp.targetLocations());
        assertEquals(2, icp.companySize().orElseThrow().minEmployees());
        assertEquals(18, icp.companySize().orElseThrow().maxEmployees());
    }

    @Test
    void incoherentOrMissingSizeRangeBecomesUnspecified() {
        IcpExtraction extraction = new IcpExtraction(
                List.of(), List.of(), List.of(), List.of(), List.of(), 50, 10);
        KnowledgeEngine engine = new KnowledgeEngine(new StubLLMProvider(extraction));

        IdealCustomerProfile icp = engine.understand(knowledgeBaseWith("some knowledge"));

        assertEquals(java.util.Optional.empty(), icp.companySize());
    }

    @Test
    void sendsKnowledgeBaseContentAsContext() {
        StubLLMProvider stub = new StubLLMProvider(
                new IcpExtraction(List.of(), List.of(), List.of(), List.of(), List.of(), null, null));
        KnowledgeEngine engine = new KnowledgeEngine(stub);

        engine.understand(knowledgeBaseWith("We sell an MES for factories"));

        assertEquals("We sell an MES for factories", stub.lastRequest.get().context().get(0).content());
    }
}
