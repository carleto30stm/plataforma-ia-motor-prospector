package group.ayi.prospector.api;

import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;
import group.ayi.prospector.domain.prospect.ProspectStatus;
import group.ayi.prospector.engines.outreach.OutreachEngine;
import group.ayi.prospector.pipeline.ProspectAssessment;
import group.ayi.prospector.pipeline.ProspectRepository;
import group.ayi.prospector.pipeline.ProspectingRun;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import group.ayi.prospector.pipeline.SavedProspect;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/**
 * Turns a ranked {@code ProspectAssessment} into a {@link Prospect} — the user's decision to
 * pursue a company — and generates its {@link OutreachStrategy}.
 *
 * <p>Affinity is a calculation; a Prospect is a decision (see docs/domain-model.md). This
 * controller is where that decision gets made and persisted; it holds no business rules of
 * its own.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
public class ProspectDecisionController {

    private final ProspectingRunRepository runs;
    private final ProspectRepository prospects;
    private final OutreachEngine outreachEngine;

    public ProspectDecisionController(ProspectingRunRepository runs, ProspectRepository prospects,
                                       OutreachEngine outreachEngine) {
        this.runs = runs;
        this.prospects = prospects;
        this.outreachEngine = outreachEngine;
    }

    /** Elevates the assessment at {@code index} within a run to a saved Prospect decision. */
    @PostMapping("/runs/{runId}/companies/{index}/decision")
    public SavedProspect decide(@PathVariable String workspaceId, @PathVariable String runId,
                                @PathVariable int index) {
        ProspectingRun run = runs.findById(workspaceId, runId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No run " + runId));
        List<ProspectAssessment> assessments = run.result().assessments();
        if (index < 0 || index >= assessments.size()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                    "No company at index " + index + " in run " + runId);
        }
        ProspectAssessment assessment = assessments.get(index);
        Prospect prospect = new Prospect(
                assessment.company(), assessment.affinity(), assessment.reasoning(), ProspectStatus.SAVED);
        return prospects.save(workspaceId, prospect);
    }

    @GetMapping("/saved-prospects")
    public List<SavedProspect> list(@PathVariable String workspaceId) {
        return prospects.findByWorkspace(workspaceId);
    }

    @GetMapping("/saved-prospects/{id}")
    public ResponseEntity<SavedProspect> get(@PathVariable String workspaceId, @PathVariable String id) {
        return ResponseEntity.of(prospects.findById(workspaceId, id));
    }

    /** Generates the first-contact strategy for a saved decision and persists it alongside it. */
    @PostMapping("/saved-prospects/{id}/outreach")
    public SavedProspect generateOutreach(@PathVariable String workspaceId, @PathVariable String id) {
        SavedProspect saved = prospects.findById(workspaceId, id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No saved prospect " + id));
        OutreachStrategy strategy = outreachEngine.strategize(saved.prospect());
        return prospects.attachOutreachStrategy(workspaceId, id, strategy);
    }
}
