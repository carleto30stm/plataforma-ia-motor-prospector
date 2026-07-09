package group.ayi.prospector.api;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.outreach.OutreachChannel;
import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.ProspectStatus;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import group.ayi.prospector.engines.outreach.OutreachEngine;
import group.ayi.prospector.engines.outreach.OutreachExtraction;
import group.ayi.prospector.pipeline.ProspectAssessment;
import group.ayi.prospector.pipeline.ProspectRepository;
import group.ayi.prospector.pipeline.ProspectingResult;
import group.ayi.prospector.pipeline.ProspectingRun;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import group.ayi.prospector.pipeline.SavedProspect;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/**
 * Plain unit test: the controller is exercised directly (no HTTP layer) with in-memory stub
 * repositories, the same style as the Engine tests.
 */
class ProspectDecisionControllerTest {

    private static final class InMemoryRuns implements ProspectingRunRepository {
        final Map<String, ProspectingRun> byId = new HashMap<>();

        void seed(String workspaceId, String runId, ProspectingResult result) {
            byId.put(runId, new ProspectingRun(runId, workspaceId, Instant.EPOCH, result));
        }

        @Override
        public ProspectingRun save(String workspaceId, ProspectingResult result) {
            throw new UnsupportedOperationException("not used in this test");
        }

        @Override
        public Optional<ProspectingRun> findById(String workspaceId, String runId) {
            return Optional.ofNullable(byId.get(runId))
                    .filter(run -> run.workspaceId().equals(workspaceId));
        }

        @Override
        public List<ProspectingRun> findByWorkspace(String workspaceId) {
            throw new UnsupportedOperationException("not used in this test");
        }
    }

    private static final class InMemoryProspects implements ProspectRepository {
        final List<SavedProspect> saved = new ArrayList<>();

        @Override
        public SavedProspect save(String workspaceId, group.ayi.prospector.domain.prospect.Prospect prospect) {
            SavedProspect result = new SavedProspect(
                    UUID.randomUUID().toString(), workspaceId, Instant.EPOCH, prospect, Optional.empty());
            saved.add(result);
            return result;
        }

        @Override
        public SavedProspect attachOutreachStrategy(String workspaceId, String id, OutreachStrategy strategy) {
            SavedProspect existing = findById(workspaceId, id).orElseThrow();
            SavedProspect updated = existing.withOutreachStrategy(strategy);
            saved.remove(existing);
            saved.add(updated);
            return updated;
        }

        @Override
        public Optional<SavedProspect> findById(String workspaceId, String id) {
            return saved.stream().filter(s -> s.workspaceId().equals(workspaceId) && s.id().equals(id)).findFirst();
        }

        @Override
        public List<SavedProspect> findByWorkspace(String workspaceId) {
            return saved.stream().filter(s -> s.workspaceId().equals(workspaceId)).toList();
        }
    }

    private static final class FixedOutreachLLM implements LLMProvider {
        @Override
        public LlmResponse complete(LlmRequest request) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T complete(LlmRequest request, Class<T> schema) {
            return (T) new OutreachExtraction("LINKEDIN", "Hi, noticed Acme runs its own lines...",
                    List.of("Lot traceability"));
        }
    }

    private static ProspectAssessment assessment(String companyName) {
        IdealCustomerProfile icp = new IdealCustomerProfile(List.of(), List.of(), List.of(), List.of());
        ReasoningSession reasoning = new ReasoningSession(
                icp, new CompanyProfile(companyName, List.of()), List.of(), "Strong fit.");
        Affinity affinity = new Affinity(72, Priority.HIGH, Confidence.HIGH, List.of());
        return new ProspectAssessment(new Company(companyName, companyName + ".com", ""),
                new CompanyProfile(companyName, List.of()), reasoning, affinity);
    }

    @Test
    void decideElevatesTheAssessmentAtIndexToASavedProspect() {
        InMemoryRuns runs = new InMemoryRuns();
        IdealCustomerProfile icp = new IdealCustomerProfile(List.of(), List.of(), List.of(), List.of());
        runs.seed("ws-1", "run-1", new ProspectingResult(icp, List.of(assessment("Acme Foods"))));
        InMemoryProspects prospects = new InMemoryProspects();
        ProspectDecisionController controller = new ProspectDecisionController(
                runs, prospects, new OutreachEngine(new FixedOutreachLLM()));

        SavedProspect result = controller.decide("ws-1", "run-1", 0);

        assertEquals("Acme Foods", result.prospect().company().name());
        assertEquals(ProspectStatus.SAVED, result.prospect().status());
        assertEquals(1, prospects.findByWorkspace("ws-1").size());
    }

    @Test
    void decideOnUnknownRunReturns404() {
        ProspectDecisionController controller = new ProspectDecisionController(
                new InMemoryRuns(), new InMemoryProspects(), new OutreachEngine(new FixedOutreachLLM()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.decide("ws-1", "missing-run", 0));
        assertEquals(NOT_FOUND, error.getStatusCode());
    }

    @Test
    void decideOnOutOfRangeIndexReturns404() {
        InMemoryRuns runs = new InMemoryRuns();
        IdealCustomerProfile icp = new IdealCustomerProfile(List.of(), List.of(), List.of(), List.of());
        runs.seed("ws-1", "run-1", new ProspectingResult(icp, List.of(assessment("Acme Foods"))));
        ProspectDecisionController controller = new ProspectDecisionController(
                runs, new InMemoryProspects(), new OutreachEngine(new FixedOutreachLLM()));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
                () -> controller.decide("ws-1", "run-1", 5));
        assertEquals(NOT_FOUND, error.getStatusCode());
    }

    @Test
    void generateOutreachAttachesTheStrategyToTheSavedDecision() {
        InMemoryProspects prospects = new InMemoryProspects();
        IdealCustomerProfile icp = new IdealCustomerProfile(List.of(), List.of(), List.of(), List.of());
        ReasoningSession reasoning = new ReasoningSession(
                icp, new CompanyProfile("Acme Foods", List.of()), List.of(), "Strong fit.");
        Affinity affinity = new Affinity(72, Priority.HIGH, Confidence.HIGH, List.of());
        SavedProspect saved = prospects.save("ws-1", new group.ayi.prospector.domain.prospect.Prospect(
                new Company("Acme Foods", "acme.com", ""), affinity, reasoning, ProspectStatus.SAVED));
        ProspectDecisionController controller = new ProspectDecisionController(
                new InMemoryRuns(), prospects, new OutreachEngine(new FixedOutreachLLM()));

        SavedProspect updated = controller.generateOutreach("ws-1", saved.id());

        assertEquals(OutreachChannel.LINKEDIN, updated.outreachStrategy().orElseThrow().channel());
        assertTrue(updated.outreachStrategy().orElseThrow().message().contains("Acme"));
    }
}
