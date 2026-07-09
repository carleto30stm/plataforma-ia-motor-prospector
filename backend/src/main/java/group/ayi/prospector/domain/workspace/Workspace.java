package group.ayi.prospector.domain.workspace;

import java.util.Objects;

/**
 * Root container: isolates one user's knowledge and results.
 *
 * <p>Answers: whose analysis is this?
 */
public record Workspace(String id, String owner, String name) {

    public Workspace {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(name, "name");
    }
}
