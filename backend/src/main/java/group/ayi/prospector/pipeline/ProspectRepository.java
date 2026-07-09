package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for decided {@link Prospect}s. Owned by the application layer;
 * implemented in infrastructure. The implementation assigns id and timestamp on save.
 */
public interface ProspectRepository {

    SavedProspect save(String workspaceId, Prospect prospect);

    /** Attaches the generated {@link OutreachStrategy} to an already-saved decision. */
    SavedProspect attachOutreachStrategy(String workspaceId, String id, OutreachStrategy strategy);

    Optional<SavedProspect> findById(String workspaceId, String id);

    /** Newest first. */
    List<SavedProspect> findByWorkspace(String workspaceId);
}
