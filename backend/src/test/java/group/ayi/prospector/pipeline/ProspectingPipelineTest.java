package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.KnowledgeBaseRepository;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.provider.LlmResponse;
import group.ayi.prospector.domain.provider.SearchKind;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.domain.provider.SearchQuery;
import group.ayi.prospector.domain.provider.SearchResult;
import group.ayi.prospector.domain.shared.DocumentType;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import group.ayi.prospector.engines.discovery.DiscoveryEngine;
import group.ayi.prospector.engines.ingestion.IngestionEngine;
import group.ayi.prospector.engines.knowledge.IcpExtraction;
import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import group.ayi.prospector.engines.knowledge.PersonaExtraction;
import group.ayi.prospector.engines.reasoning.HypothesisExtraction;
import group.ayi.prospector.engines.reasoning.ReasoningEngine;
import group.ayi.prospector.engines.reasoning.ReasoningExtraction;
import group.ayi.prospector.engines.research.AttributeExtraction;
import group.ayi.prospector.engines.research.ResearchEngine;
import group.ayi.prospector.engines.research.ResearchExtraction;
import group.ayi.prospector.engines.scoring.ScoringEngine;
import group.ayi.prospector.infrastructure.provider.MarkdownDocumentParser;
import group.ayi.prospector.api.DocumentInput;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * End-to-end unit test: real Engines wired together, exercised through the orchestrator with
 * stub providers. Proves the whole chain runs and produces ranked, explainable assessments.
 */
class ProspectingPipelineTest {

    /** Returns the right structured object per engine, based on the requested schema. */
    private static final class SchemaAwareLLM implements LLMProvider {
        @Override
        public LlmResponse complete(LlmRequest request) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        @SuppressWarnings("unchecked")
        public <T> T complete(LlmRequest request, Class<T> schema) {
            if (schema == IcpExtraction.class) {
                return (T) new IcpExtraction(
                        List.of("Food Manufacturing"),
                        List.of(new PersonaExtraction("Plant Manager", "runs the plant")),
                        List.of("Lack of traceability"),
                        List.of("has production lines"),
                        List.of("Argentina"),
                        2, 18);
            }
            if (schema == ResearchExtraction.class) {
                return (T) new ResearchExtraction(
                        "A food manufacturer.",
                        List.of(new AttributeExtraction("production", "Own lines", List.of(0))));
            }
            if (schema == ReasoningExtraction.class) {
                return (T) new ReasoningExtraction(
                        List.of(new HypothesisExtraction("Likely needs traceability", "HIGH", List.of(0))),
                        "Strong fit on production.");
            }
            throw new IllegalStateException("unexpected schema " + schema);
        }
    }

    private static final class OneResultSearch implements SearchProvider {
        @Override
        public boolean supports(SearchKind kind) {
            return true;
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            return List.of(new SearchResult("Acme Foods", "acme.com", "makes packaged food",
                    new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH)));
        }
    }

    /** Discovery finds two candidates; only Acme's own Research query returns anything. */
    private static final class OneEvidencedOneGhostSearch implements SearchProvider {
        @Override
        public boolean supports(SearchKind kind) {
            return true;
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            if (query.terms().contains("Food Manufacturing")) {
                return List.of(
                        new SearchResult("Acme Foods", "acme.com", "makes packaged food",
                                new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH)),
                        new SearchResult("Ghost Co", "ghost.com", "no public trace",
                                new SourceRef(SourceKind.URL, "ghost.com", Instant.EPOCH)));
            }
            if (query.terms().contains("acme.com")) {
                return List.of(new SearchResult("Acme news", "acme.com/news", "runs its own production lines",
                        new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH)));
            }
            return List.of(); // Ghost Co's own Research query: nothing found.
        }
    }

    /** Discovery finds two candidates; Acme researches fine, Broke Co's search dies on quota. */
    private static final class QuotaFailingSearch implements SearchProvider {
        @Override
        public boolean supports(SearchKind kind) {
            return kind == SearchKind.WEB;
        }

        @Override
        public List<SearchResult> search(SearchQuery query) {
            if (query.terms().contains("Food Manufacturing")) {
                return List.of(
                        new SearchResult("Acme Foods", "acme.com", "makes packaged food",
                                new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH)),
                        new SearchResult("Broke Co", "broke.com", "another factory",
                                new SourceRef(SourceKind.URL, "broke.com", Instant.EPOCH)));
            }
            if (query.terms().contains("acme.com")) {
                return List.of(new SearchResult("Acme news", "acme.com/news", "runs its own production lines",
                        new SourceRef(SourceKind.URL, "acme.com", Instant.EPOCH)));
            }
            throw new group.ayi.prospector.domain.provider.ProviderError(
                    "google-search", group.ayi.prospector.domain.provider.ProviderError.Code.RATE_LIMIT,
                    true, "quota exceeded", null);
        }
    }

    /** Counts every LLM call, to prove the skipped company never reaches the LLM. */
    private static final class CountingLLM implements LLMProvider {
        private final LLMProvider delegate;
        private final java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();

        private CountingLLM(LLMProvider delegate) {
            this.delegate = delegate;
        }

        @Override
        public LlmResponse complete(LlmRequest request) {
            calls.incrementAndGet();
            return delegate.complete(request);
        }

        @Override
        public <T> T complete(LlmRequest request, Class<T> schema) {
            calls.incrementAndGet();
            return delegate.complete(request, schema);
        }
    }

    private static final class InMemoryKnowledgeBases implements KnowledgeBaseRepository {
        final Map<String, KnowledgeBase> saved = new HashMap<>();

        @Override
        public void save(KnowledgeBase knowledgeBase) {
            saved.put(knowledgeBase.workspaceId(), knowledgeBase);
        }

        @Override
        public Optional<KnowledgeBase> findByWorkspace(String workspaceId) {
            return Optional.ofNullable(saved.get(workspaceId));
        }
    }

    private static final class InMemoryRuns implements ProspectingRunRepository {
        final List<ProspectingRun> saved = new ArrayList<>();

        @Override
        public ProspectingRun save(String workspaceId, ProspectingResult result) {
            ProspectingRun run = new ProspectingRun("run-" + (saved.size() + 1), workspaceId,
                    Instant.EPOCH, result);
            saved.add(run);
            return run;
        }

        @Override
        public Optional<ProspectingRun> findById(String workspaceId, String runId) {
            return saved.stream()
                    .filter(r -> r.workspaceId().equals(workspaceId) && r.id().equals(runId))
                    .findFirst();
        }

        @Override
        public List<ProspectingRun> findByWorkspace(String workspaceId) {
            return saved.stream().filter(r -> r.workspaceId().equals(workspaceId)).toList();
        }
    }

    private final InMemoryKnowledgeBases knowledgeBases = new InMemoryKnowledgeBases();
    private final InMemoryRuns runs = new InMemoryRuns();

    private ProspectingPipeline pipeline() {
        LLMProvider llm = new SchemaAwareLLM();
        SearchProvider search = new OneResultSearch();
        return new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
    }

    @Test
    void runsDocumentsToRankedProspects() {
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        ProspectingRun run = pipeline().run("ws-1", documents);
        ProspectingResult result = run.result();

        // Understanding happened.
        assertEquals("Food Manufacturing", result.idealCustomerProfile().targetIndustries().get(0).name());

        // One candidate discovered, researched, reasoned and scored.
        assertEquals(1, result.assessments().size());
        ProspectAssessment assessment = result.assessments().get(0);
        assertEquals("Acme Foods", assessment.company().name());
        assertFalse(assessment.reasoning().hypotheses().isEmpty());
        // 1 HIGH, evidence-backed hypothesis -> 30 points, reconstructable.
        assertEquals(30, assessment.affinity().score());
        assertFalse(assessment.affinity().contributions().isEmpty());

        // Source knowledge and the full run were persisted.
        assertTrue(knowledgeBases.findByWorkspace("ws-1").isPresent());
        assertEquals(List.of(run), runs.findByWorkspace("ws-1"));
    }

    @Test
    void companyWithNoResearchEvidenceSkipsReasoningWithoutCallingTheLlm() {
        CountingLLM llm = new CountingLLM(new SchemaAwareLLM());
        SearchProvider search = new OneEvidencedOneGhostSearch();
        ProspectingPipeline pipeline = new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        ProspectingResult result = pipeline.run("ws-2", documents).result();

        assertEquals(2, result.assessments().size());
        ProspectAssessment ghost = result.assessments().stream()
                .filter(a -> a.company().name().equals("Ghost Co")).findFirst().orElseThrow();
        assertEquals(0, ghost.affinity().score());
        assertTrue(ghost.reasoning().hypotheses().isEmpty());
        assertTrue(ghost.reasoning().explanation().contains("No se investigó"));

        ProspectAssessment acme = result.assessments().stream()
                .filter(a -> a.company().name().equals("Acme Foods")).findFirst().orElseThrow();
        assertFalse(acme.reasoning().hypotheses().isEmpty());

        // Knowledge (1) + Research and Reasoning for Acme only (2) = 3. Ghost never touches the LLM.
        assertEquals(3, llm.calls.get());
    }

    @Test
    void unchangedDocumentsReuseTheIcpWithoutCallingTheKnowledgeLlm() {
        CountingLLM llm = new CountingLLM(new SchemaAwareLLM());
        SearchProvider search = new OneResultSearch();
        ProspectingPipeline pipeline = new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        pipeline.run("ws-4", documents);
        int callsAfterFirstRun = llm.calls.get();       // understand + research + reasoning = 3

        ProspectingResult second = pipeline.run("ws-4", documents).result();

        // Same documents: no new understand call, only research + reasoning for the company.
        assertEquals(callsAfterFirstRun + 2, llm.calls.get());
        assertEquals("Food Manufacturing", second.idealCustomerProfile().targetIndustries().get(0).name());
    }

    @Test
    void discoverIsCheapAndEvaluateOnlySpendsOnChosenCompanies() {
        CountingLLM llm = new CountingLLM(new SchemaAwareLLM());
        SearchProvider search = new OneEvidencedOneGhostSearch();   // discovery finds 2
        ProspectingPipeline pipeline = new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        DiscoveryPreview preview = pipeline.discover("ws-6", documents);

        // Discovery lists candidates spending only the understanding call.
        assertEquals(2, preview.candidates().size());
        assertEquals(1, llm.calls.get());

        // The user picks one; only that one is investigated and scored.
        group.ayi.prospector.domain.company.Company acme = preview.candidates().stream()
                .filter(c -> c.name().equals("Acme Foods")).findFirst().orElseThrow();
        ProspectingResult result = pipeline
                .evaluate("ws-6", preview.idealCustomerProfile(), List.of(acme)).result();

        assertEquals(1, result.assessments().size());
        assertEquals("Acme Foods", result.assessments().get(0).company().name());
        assertEquals(3, llm.calls.get());   // + research + reasoning for Acme only
        assertEquals(1, runs.findByWorkspace("ws-6").size());
    }

    /** Understanding works; every later LLM call dies on exhausted quota. */
    private static final class ExhaustedQuotaLLM implements LLMProvider {
        private final SchemaAwareLLM delegate = new SchemaAwareLLM();
        private final java.util.concurrent.atomic.AtomicInteger calls = new java.util.concurrent.atomic.AtomicInteger();

        @Override
        public LlmResponse complete(LlmRequest request) {
            throw new UnsupportedOperationException("not used");
        }

        @Override
        public <T> T complete(LlmRequest request, Class<T> schema) {
            calls.incrementAndGet();
            if (schema == IcpExtraction.class) {
                return delegate.complete(request, schema);
            }
            throw new group.ayi.prospector.domain.provider.ProviderError(
                    "gemini", group.ayi.prospector.domain.provider.ProviderError.Code.RATE_LIMIT,
                    true, "daily quota exhausted", null);
        }
    }

    @Test
    void exhaustedQuotaStopsCallingAndRecordsTheRemainingCompanies() {
        ExhaustedQuotaLLM llm = new ExhaustedQuotaLLM();
        SearchProvider search = new OneEvidencedOneGhostSearch();   // 2 candidates, Acme first
        ProspectingPipeline pipeline = new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        ProspectingResult result = pipeline.run("ws-5", documents).result();

        // Both companies are in the run, none lost; the second was never attempted.
        assertEquals(2, result.assessments().size());
        assertTrue(result.assessments().stream()
                .allMatch(a -> a.affinity().score() == 0 && a.reasoning().hypotheses().isEmpty()));
        assertTrue(result.assessments().stream()
                .anyMatch(a -> a.reasoning().explanation().contains("se agotó durante la corrida")));
        // Knowledge (1) + Acme's failed research (1) = 2. Ghost Co never touches the LLM or search.
        assertEquals(2, llm.calls.get());
        assertEquals(1, runs.findByWorkspace("ws-5").size());
    }

    @Test
    void providerFailureOnOneCompanyDoesNotLoseTheRun() {
        SearchProvider search = new QuotaFailingSearch();
        LLMProvider llm = new SchemaAwareLLM();
        ProspectingPipeline pipeline = new ProspectingPipeline(
                new IngestionEngine(List.of(new MarkdownDocumentParser())),
                new KnowledgeEngine(llm),
                new DiscoveryEngine(search),
                new ResearchEngine(search, llm, Clock.fixed(Instant.EPOCH, ZoneOffset.UTC)),
                new ReasoningEngine(llm),
                new ScoringEngine(),
                knowledgeBases,
                runs);
        List<group.ayi.prospector.domain.knowledge.RawDocument> documents = List.of(
                new DocumentInput(DocumentType.MARKDOWN, "pitch.md",
                        "We sell an MES for food factories with lot traceability.").toRawDocument());

        // Broke Co's research throws ProviderError (quota); the run must still complete and persist.
        ProspectingResult result = pipeline.run("ws-3", documents).result();

        assertEquals(2, result.assessments().size());
        ProspectAssessment broke = result.assessments().stream()
                .filter(a -> a.company().name().equals("Broke Co")).findFirst().orElseThrow();
        assertEquals(0, broke.affinity().score());
        assertTrue(broke.reasoning().explanation().contains("falló el proveedor externo"));

        ProspectAssessment acme = result.assessments().stream()
                .filter(a -> a.company().name().equals("Acme Foods")).findFirst().orElseThrow();
        assertFalse(acme.reasoning().hypotheses().isEmpty());
        assertEquals(1, runs.findByWorkspace("ws-3").size());
    }
}
