package group.ayi.prospector.domain.knowledge;

import java.util.List;
import java.util.Objects;

/**
 * The user's source knowledge: normalized documents for a Workspace.
 *
 * <p>Immutable. It is never modified. Engines only derive new knowledge from it.
 */
public record KnowledgeBase(String workspaceId, List<ParsedDocument> documents) {

    public KnowledgeBase {
        Objects.requireNonNull(workspaceId, "workspaceId");
        documents = List.copyOf(documents == null ? List.of() : documents);
    }
}
