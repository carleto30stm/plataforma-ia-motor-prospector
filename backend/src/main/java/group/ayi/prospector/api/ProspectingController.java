package group.ayi.prospector.api;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.pipeline.DiscoveryPreview;
import group.ayi.prospector.pipeline.ProspectingPipeline;
import group.ayi.prospector.pipeline.ProspectingRun;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * Full pipeline: raw documents in, ranked and explainable prospect assessments out.
 *
 * <p>Understanding → Discovery → Research → Reasoning → Scoring. Every run is persisted
 * with its full chain and can be retrieved later.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
public class ProspectingController {

    private final ProspectingPipeline pipeline;
    private final ProspectingRunRepository runs;

    public ProspectingController(ProspectingPipeline pipeline, ProspectingRunRepository runs) {
        this.pipeline = pipeline;
        this.runs = runs;
    }

    /** Full automatic pipeline: discovers and evaluates every candidate found. */
    @PostMapping("/prospects")
    public ProspectingRun prospects(@PathVariable String workspaceId,
                                    @RequestBody ProspectingRequest request) {
        List<RawDocument> documents = request.documents().stream()
                .map(DocumentInput::toRawDocument)
                .toList();
        return pipeline.run(workspaceId, documents);
    }

    /**
     * Cheap preview: ICP + candidate companies, no per-company LLM spend. The user reviews
     * the list (e.g. 400 found, credits for 40) and then posts the chosen ones to
     * {@code /prospects/evaluate}.
     */
    @PostMapping("/discover")
    public DiscoveryPreview discover(@PathVariable String workspaceId,
                                     @RequestBody ProspectingRequest request) {
        List<RawDocument> documents = request.documents().stream()
                .map(DocumentInput::toRawDocument)
                .toList();
        return pipeline.discover(workspaceId, documents);
    }

    /** Evaluates only the given companies, with the ICP returned by {@code /discover}. */
    @PostMapping("/prospects/evaluate")
    public ProspectingRun evaluate(@PathVariable String workspaceId,
                                   @RequestBody EvaluateRequest request) {
        if (request.idealCustomerProfile() == null || request.companies() == null || request.companies().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "idealCustomerProfile y companies (al menos una) son obligatorios");
        }
        return pipeline.evaluate(workspaceId, request.idealCustomerProfile(), request.companies());
    }

    @GetMapping("/prospects")
    public List<RunSummary> list(@PathVariable String workspaceId) {
        return runs.findByWorkspace(workspaceId).stream()
                .map(run -> new RunSummary(run.id(), run.createdAt(), run.result().assessments().size()))
                .toList();
    }

    @GetMapping("/prospects/{runId}")
    public ResponseEntity<ProspectingRun> get(@PathVariable String workspaceId, @PathVariable String runId) {
        return ResponseEntity.of(runs.findById(workspaceId, runId));
    }

    public record ProspectingRequest(List<DocumentInput> documents) {
    }

    public record EvaluateRequest(IdealCustomerProfile idealCustomerProfile, List<Company> companies) {
    }

    public record RunSummary(String id, Instant createdAt, int assessments) {
    }
}
