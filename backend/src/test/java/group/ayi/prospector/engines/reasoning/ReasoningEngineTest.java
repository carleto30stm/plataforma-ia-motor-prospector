package group.ayi.prospector.engines.reasoning;

import group.ayi.prospector.domain.company.CompanyAttribute;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.research.Evidence;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit test: the Reasoning Engine is a POJO, exercised with a stub LLMProvider and a
 * hand-made CompanyProfile fixture (Research is not built yet).
 */
class ReasoningEngineTest {

    private static final Evidence E0 = new Evidence(
            "Job posting for production line operators",
            new SourceRef(SourceKind.URL, "linkedin.com/jobs", Instant.EPOCH));
    private static final Evidence E1 = new Evidence(
            "Website describes sourcing of agricultural raw materials",
            new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH));

    private static CompanyProfile companyProfile() {
        return new CompanyProfile("Acme Foods", List.of(
                new CompanyAttribute("production", "Runs its own production lines", List.of(E0)),
                new CompanyAttribute("raw materials", "Uses agricultural raw materials", List.of(E1))));
    }

    private static IdealCustomerProfile idealCustomerProfile() {
        return new IdealCustomerProfile(
                List.of(new Industry("Food Manufacturing")),
                List.of(new BuyerPersona("Plant Manager", "runs the plant")),
                List.of(new Pain("Lack of production traceability")),
                List.of("has production lines"));
    }

    private static final class StubLLMProvider implements LLMProvider {
        private final ReasoningExtraction extraction;
        private final AtomicReference<LlmRequest> lastRequest = new AtomicReference<>();

        private StubLLMProvider(ReasoningExtraction extraction) {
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
    void buildsReasoningSessionFromExtraction() {
        ReasoningExtraction extraction = new ReasoningExtraction(
                List.of(
                        new HypothesisExtraction("The company manufactures in-house", "HIGH", List.of(0)),
                        new HypothesisExtraction("It likely needs raw-material traceability", "medium", List.of(1, 9))),
                "The company matches the target profile on production and raw materials.");
        ReasoningEngine engine = new ReasoningEngine(new StubLLMProvider(extraction));

        ReasoningSession session = engine.reason(idealCustomerProfile(), companyProfile());

        assertEquals(2, session.hypotheses().size());
        assertEquals(Confidence.HIGH, session.hypotheses().get(0).confidence());
        assertEquals(List.of(E0), session.hypotheses().get(0).evidence());
        // "medium" is parsed case-insensitively; the out-of-range index 9 is dropped
        assertEquals(Confidence.MEDIUM, session.hypotheses().get(1).confidence());
        assertEquals(List.of(E1), session.hypotheses().get(1).evidence());
        assertTrue(session.explanation().contains("production"));
    }

    @Test
    void sendsCompanyProfileAsContext() {
        StubLLMProvider stub = new StubLLMProvider(new ReasoningExtraction(List.of(), ""));
        ReasoningEngine engine = new ReasoningEngine(stub);

        engine.reason(idealCustomerProfile(), companyProfile());

        String context = stub.lastRequest.get().context().stream()
                .map(block -> block.content())
                .reduce("", (a, b) -> a + "\n" + b);
        assertTrue(context.contains("Acme Foods"));
        assertTrue(context.contains("[0]"));
    }
}
