package group.ayi.prospector.domain.workspace;

import java.util.List;
import java.util.Optional;

/**
 * Persistence port for {@link Workspace}. Owned by the domain; implemented in infrastructure.
 */
public interface WorkspaceRepository {

    Workspace save(Workspace workspace);

    Optional<Workspace> findById(String id);

    /** All workspaces, ordered by name. */
    List<Workspace> findAll();
}
