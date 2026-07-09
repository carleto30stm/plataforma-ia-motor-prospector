package group.ayi.prospector.engines.outreach;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.outreach.OutreachChannel;
import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;
import group.ayi.prospector.domain.prospect.ProspectStatus;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.Hypothesis;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Pure unit test: the Outreach Engine is a POJO, exercised with a stub LLMProvider.
 */
class OutreachEngineTest {

    private static Prospect prospect() {
        IdealCustomerProfile icp = new IdealCustomerProfile(
                List.of(new Industry("Food Manufacturing")),
                List.of(new BuyerPersona("Plant Manager", "runs the plant")),
                List.of(new Pain("Lack of production traceability")),
                List.of("has production lines"));
        ReasoningSession reasoning = new ReasoningSession(
                icp,
                new CompanyProfile("Acme Foods", List.of()),
                List.of(new Hypothesis("Likely needs traceability", Confidence.HIGH, List.of())),
                "Strong fit on production.");
        Affinity affinity = new Affinity(72, Priority.HIGH, Confidence.HIGH, List.of());
        return new Prospect(new Company("Acme Foods", "acme.com", ""), affinity, reasoning, ProspectStatus.SAVED);
    }

    private static final class StubLLMProvider implements LLMProvider {
        private final OutreachExtraction extraction;
        private final AtomicReference<LlmRequest> lastRequest = new AtomicReference<>();

        private StubLLMProvider(OutreachExtraction extraction) {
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
    void buildsOutreachStrategyFromExtraction() {
        OutreachExtraction extraction = new OutreachExtraction(
                "linkedin", "Hi, noticed Acme runs its own production lines...",
                List.of("Lot traceability", "Multi-line control"));
        OutreachEngine engine = new OutreachEngine(new StubLLMProvider(extraction));

        OutreachStrategy strategy = engine.strategize(prospect());

        assertEquals(OutreachChannel.LINKEDIN, strategy.channel()); // parsed case-insensitively
        assertTrue(strategy.message().contains("Acme"));
        assertEquals(2, strategy.arguments().size());
    }

    @Test
    void unknownChannelDefaultsToEmailAndContextCarriesTheWhy() {
        StubLLMProvider stub = new StubLLMProvider(new OutreachExtraction("smoke-signal", "msg", List.of()));
        OutreachEngine engine = new OutreachEngine(stub);

        OutreachStrategy strategy = engine.strategize(prospect());

        assertEquals(OutreachChannel.EMAIL, strategy.channel());
        String context = stub.lastRequest.get().context().get(0).content();
        assertTrue(context.contains("Acme Foods"));
        assertTrue(context.contains("Likely needs traceability"));
    }
}
