package group.ayi.prospector.pipeline;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for pipeline runs. Owned by the application layer; implemented in
 * infrastructure. The implementation assigns id and timestamp on save.
 */
public interface ProspectingRunRepository {

    ProspectingRun save(String workspaceId, ProspectingResult result);

    Optional<ProspectingRun> findById(String workspaceId, String runId);

    /** Newest first. */
    List<ProspectingRun> findByWorkspace(String workspaceId);
}
