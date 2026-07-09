package group.ayi.prospector.api;

import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.engines.ingestion.IngestionEngine;
import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Understanding only: raw documents in, Ideal Customer Profile out.
 *
 * <p>Ingestion Engine → Knowledge Engine. Useful to confirm the generated knowledge before
 * prospecting.
 */
@RestController
@RequestMapping("/api/workspaces/{workspaceId}")
public class UnderstandingController {

    private final IngestionEngine ingestionEngine;
    private final KnowledgeEngine knowledgeEngine;

    public UnderstandingController(IngestionEngine ingestionEngine, KnowledgeEngine knowledgeEngine) {
        this.ingestionEngine = ingestionEngine;
        this.knowledgeEngine = knowledgeEngine;
    }

    @PostMapping("/understand")
    public IdealCustomerProfile understand(@PathVariable String workspaceId,
                                           @RequestBody UnderstandRequest request) {
        List<RawDocument> documents = request.documents().stream()
                .map(DocumentInput::toRawDocument)
                .toList();
        KnowledgeBase knowledgeBase = ingestionEngine.ingest(workspaceId, documents);
        return knowledgeEngine.understand(knowledgeBase);
    }

    public record UnderstandRequest(List<DocumentInput> documents) {
    }
}
