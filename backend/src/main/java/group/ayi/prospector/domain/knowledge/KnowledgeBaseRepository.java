package group.ayi.prospector.domain.knowledge;

import java.util.Optional;

/**
 * Persistence port for the source knowledge of a Workspace.
 *
 * <p>The platform never mutates a stored KnowledgeBase; a new ingestion by the user replaces
 * it as a whole. Derived knowledge is stored separately (see ProspectingRunRepository).
 */
public interface KnowledgeBaseRepository {

    void save(KnowledgeBase knowledgeBase);

    Optional<KnowledgeBase> findByWorkspace(String workspaceId);
}
