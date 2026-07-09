package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.KnowledgeBaseRepository;
import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.provider.ProviderError;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.engines.discovery.DiscoveryEngine;
import group.ayi.prospector.engines.ingestion.IngestionEngine;
import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import group.ayi.prospector.engines.reasoning.ReasoningEngine;
import group.ayi.prospector.engines.research.ResearchEngine;
import group.ayi.prospector.engines.research.ResearchResult;
import group.ayi.prospector.engines.scoring.ScoringEngine;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Orchestrates the full pipeline: documents → understanding → discovery → research →
 * reasoning → scoring → ranked, explainable recommendations.
 *
 * <p>It composes the Engines; the Engines never call each other. Plain Java, no framework
 * dependency.
 */
public class ProspectingPipeline {

    private static final Logger log = LoggerFactory.getLogger(ProspectingPipeline.class);

    private final IngestionEngine ingestion;
    private final KnowledgeEngine knowledge;
    private final DiscoveryEngine discovery;
    private final ResearchEngine research;
    private final ReasoningEngine reasoning;
    private final ScoringEngine scoring;
    private final KnowledgeBaseRepository knowledgeBases;
    private final ProspectingRunRepository runs;

    public ProspectingPipeline(IngestionEngine ingestion, KnowledgeEngine knowledge, DiscoveryEngine discovery,
                               ResearchEngine research, ReasoningEngine reasoning, ScoringEngine scoring,
                               KnowledgeBaseRepository knowledgeBases, ProspectingRunRepository runs) {
        this.ingestion = Objects.requireNonNull(ingestion, "ingestion");
        this.knowledge = Objects.requireNonNull(knowledge, "knowledge");
        this.discovery = Objects.requireNonNull(discovery, "discovery");
        this.research = Objects.requireNonNull(research, "research");
        this.reasoning = Objects.requireNonNull(reasoning, "reasoning");
        this.scoring = Objects.requireNonNull(scoring, "scoring");
        this.knowledgeBases = Objects.requireNonNull(knowledgeBases, "knowledgeBases");
        this.runs = Objects.requireNonNull(runs, "runs");
    }

    /** Full pipeline: discover everything and evaluate every candidate found. */
    public ProspectingRun run(String workspaceId, List<RawDocument> documents) {
        DiscoveryPreview preview = discover(workspaceId, documents);
        return evaluate(workspaceId, preview.idealCustomerProfile(), preview.candidates());
    }

    /**
     * The cheap half: understand the product (one LLM call, skipped when the documents are
     * unchanged) and list candidate companies via the search provider. No LLM is spent per
     * company, so the user can review the list — and their remaining credits — before paying
     * for {@link #evaluate}.
     */
    public DiscoveryPreview discover(String workspaceId, List<RawDocument> documents) {
        log.info("[{}] Ingiriendo {} documento(s)", workspaceId, documents.size());
        // 1. Understand the product. The source knowledge is persisted as-is (immutable).
        KnowledgeBase knowledgeBase = ingestion.ingest(workspaceId, documents);

        IdealCustomerProfile idealCustomerProfile = reusableProfile(workspaceId, knowledgeBase).orElse(null);
        if (idealCustomerProfile == null) {
            knowledgeBases.save(knowledgeBase);
            log.info("[{}] Entendiendo el negocio (Knowledge Engine)", workspaceId);
            idealCustomerProfile = knowledge.understand(knowledgeBase);
        } else {
            log.info("[{}] Documentos sin cambios: se reutiliza el ICP de la última corrida", workspaceId);
        }

        log.info("[{}] Buscando empresas candidatas (Discovery Engine)", workspaceId);
        List<Company> candidates = discovery.discover(idealCustomerProfile);
        log.info("[{}] {} empresa(s) candidata(s) encontrada(s)", workspaceId, candidates.size());
        return new DiscoveryPreview(idealCustomerProfile, candidates);
    }

    /** The expensive half: investigate, reason about and score the given companies (~2 LLM calls each). */
    public ProspectingRun evaluate(String workspaceId, IdealCustomerProfile idealCustomerProfile, List<Company> candidates) {
        Objects.requireNonNull(idealCustomerProfile, "idealCustomerProfile");
        Objects.requireNonNull(candidates, "candidates");

        // 2. Investigate, reason and score each company.
        List<ProspectAssessment> assessments = new ArrayList<>();
        for (int i = 0; i < candidates.size(); i++) {
            Company company = candidates.get(i);
            try {
                log.info("[{}] Investigando a {} (Research Engine)", workspaceId, company.name());
                ResearchResult researched = research.research(company);

                // No public information at all: there is nothing to reason about, so don't pay
                // for the Reasoning LLM call either. Same explicit, evidence-based stance the
                // domain already takes for a Hypothesis with no evidence — uncertainty, not fact.
                if (researched.report().evidence().isEmpty()) {
                    log.info("[{}] Sin evidencia para {}, se salta el razonamiento", workspaceId, company.name());
                    ReasoningSession emptySession = new ReasoningSession(
                            idealCustomerProfile, researched.companyProfile(), List.of(),
                            "No se investigó en profundidad: la búsqueda no encontró información pública sobre esta empresa.");
                    assessments.add(new ProspectAssessment(company, researched.companyProfile(), emptySession, scoring.score(List.of())));
                    continue;
                }

                log.info("[{}] Razonando sobre {} (Reasoning Engine)", workspaceId, company.name());
                ReasoningSession session = reasoning.reason(idealCustomerProfile, researched.companyProfile());

                log.info("[{}] Calculando afinidad para {} (Scoring Engine)", workspaceId, company.name());
                Affinity affinity = scoring.score(session.hypotheses());
                assessments.add(new ProspectAssessment(company, researched.companyProfile(), session, affinity));
            } catch (ProviderError e) {
                // ponytail: a provider failure (quota, permisos, caída) on one company must not
                // lose the whole run — record the miss and keep going with the rest.
                log.warn("[{}] Falló la evaluación de {} ({} {}), se continúa con el resto: {}",
                        workspaceId, company.name(), e.provider(), e.code(), e.getMessage());
                assessments.add(unassessed(company, idealCustomerProfile,
                        "No se pudo evaluar: falló el proveedor externo '" + e.provider() + "' (" + e.code() + ")."));
                if (e.code() == ProviderError.Code.RATE_LIMIT) {
                    // The provider already waited out its per-minute window before throwing;
                    // RATE_LIMIT here means credits/daily quota are gone. Stop calling — record
                    // the remaining companies as not evaluated instead of failing one by one.
                    log.warn("[{}] Cuota del proveedor '{}' agotada: {} empresa(s) quedan sin evaluar",
                            workspaceId, e.provider(), candidates.size() - i - 1);
                    for (Company skipped : candidates.subList(i + 1, candidates.size())) {
                        assessments.add(unassessed(skipped, idealCustomerProfile,
                                "No se pudo evaluar: la cuota del proveedor '" + e.provider() + "' se agotó durante la corrida."));
                    }
                    break;
                }
            }
        }

        // 3. Prioritize: highest affinity first. Persist the full explainable chain.
        assessments.sort(Comparator.comparingInt((ProspectAssessment a) -> a.affinity().score()).reversed());
        log.info("[{}] Corrida completa: {} empresa(s) evaluada(s)", workspaceId, assessments.size());
        return runs.save(workspaceId, new ProspectingResult(idealCustomerProfile, List.copyOf(assessments)));
    }

    /** A company the pipeline could not evaluate: empty profile, no hypotheses, score 0. */
    private ProspectAssessment unassessed(Company company, IdealCustomerProfile idealCustomerProfile, String explanation) {
        CompanyProfile emptyProfile = new CompanyProfile(company.name(), List.of());
        return new ProspectAssessment(company, emptyProfile,
                new ReasoningSession(idealCustomerProfile, emptyProfile, List.of(), explanation),
                scoring.score(List.of()));
    }

    /**
     * Same source texts → same understanding: reuse the ICP persisted with the latest run
     * instead of paying the Knowledge LLM call again. Texts are compared (not the whole
     * documents) because {@code SourceRef} carries the ingestion timestamp.
     */
    private Optional<IdealCustomerProfile> reusableProfile(String workspaceId, KnowledgeBase incoming) {
        List<String> texts = incoming.documents().stream().map(ParsedDocument::text).toList();
        boolean unchanged = knowledgeBases.findByWorkspace(workspaceId)
                .map(saved -> saved.documents().stream().map(ParsedDocument::text).toList().equals(texts))
                .orElse(false);
        if (!unchanged) {
            return Optional.empty();
        }
        return runs.findByWorkspace(workspaceId).stream()
                .max(Comparator.comparing(ProspectingRun::createdAt))
                .map(run -> run.result().idealCustomerProfile());
    }
}
