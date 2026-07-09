package group.ayi.prospector.pipeline;

import java.time.Instant;
import java.util.Objects;

/**
 * One persisted execution of the prospecting pipeline: the full explainable chain
 * (ICP used + ranked assessments with reasoning and evidence) at a point in time.
 *
 * <p>Keeps old results explainable even if the user's knowledge changes later: the ICP the
 * run was scored against travels inside {@code result}.
 */
public record ProspectingRun(String id, String workspaceId, Instant createdAt, ProspectingResult result) {

    public ProspectingRun {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(workspaceId, "workspaceId");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(result, "result");
    }
}
