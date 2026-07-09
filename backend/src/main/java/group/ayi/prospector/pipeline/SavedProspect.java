package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A persisted user decision: a {@link Prospect} the user elevated from a
 * {@code ProspectingRun}'s assessment, with its {@link OutreachStrategy} once generated.
 *
 * <p>{@code Prospect} itself carries no id (see docs/domain-model.md); this wrapper adds the
 * identity and timestamp persistence needs — the same role {@code ProspectingRun} plays for
 * {@code ProspectingResult}.
 */
public record SavedProspect(
        String id,
        String workspaceId,
        Instant createdAt,
        Prospect prospect,
        Optional<OutreachStrategy> outreachStrategy) {

    public SavedProspect {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(workspaceId, "workspaceId");
        Objects.requireNonNull(createdAt, "createdAt");
        Objects.requireNonNull(prospect, "prospect");
        outreachStrategy = outreachStrategy == null ? Optional.empty() : outreachStrategy;
    }

    /** Same decision, now with its outreach strategy attached. */
    public SavedProspect withOutreachStrategy(OutreachStrategy strategy) {
        return new SavedProspect(id, workspaceId, createdAt, prospect, Optional.of(strategy));
    }
}
