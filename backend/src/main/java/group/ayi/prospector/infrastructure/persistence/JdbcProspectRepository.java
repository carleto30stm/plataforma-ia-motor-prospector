package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;
import group.ayi.prospector.pipeline.ProspectRepository;
import group.ayi.prospector.pipeline.SavedProspect;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.UUID;

/** SQL-backed {@link ProspectRepository}: the decision and its outreach strategy, each as its own JSON column. */
public class JdbcProspectRepository implements ProspectRepository {

    private static final RowMapper<SavedProspect> ROW = (rs, i) -> new SavedProspect(
            rs.getString("id"),
            rs.getString("workspace_id"),
            rs.getTimestamp("created_at").toInstant(),
            JsonCodec.fromJson(rs.getString("prospect"), Prospect.class),
            Optional.ofNullable(rs.getString("outreach_strategy"))
                    .map(json -> JsonCodec.fromJson(json, OutreachStrategy.class)));

    private final JdbcTemplate jdbc;

    public JdbcProspectRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public SavedProspect save(String workspaceId, Prospect prospect) {
        SavedProspect saved = new SavedProspect(UUID.randomUUID().toString(), workspaceId, Instant.now(),
                prospect, Optional.empty());
        upsert(saved);
        return saved;
    }

    @Override
    public SavedProspect attachOutreachStrategy(String workspaceId, String id, OutreachStrategy strategy) {
        SavedProspect existing = findById(workspaceId, id)
                .orElseThrow(() -> new NoSuchElementException("No saved prospect " + id + " in workspace " + workspaceId));
        SavedProspect updated = existing.withOutreachStrategy(strategy);
        upsert(updated);
        return updated;
    }

    @Override
    public Optional<SavedProspect> findById(String workspaceId, String id) {
        return jdbc.query("SELECT id, workspace_id, created_at, prospect, outreach_strategy FROM saved_prospect"
                        + " WHERE workspace_id = ? AND id = ?", ROW, workspaceId, id)
                .stream().findFirst();
    }

    @Override
    public List<SavedProspect> findByWorkspace(String workspaceId) {
        return jdbc.query("SELECT id, workspace_id, created_at, prospect, outreach_strategy FROM saved_prospect"
                + " WHERE workspace_id = ? ORDER BY created_at DESC", ROW, workspaceId);
    }

    private void upsert(SavedProspect saved) {
        jdbc.update("MERGE INTO saved_prospect (id, workspace_id, created_at, prospect, outreach_strategy)"
                        + " KEY (id) VALUES (?, ?, ?, ?, ?)",
                saved.id(), saved.workspaceId(), java.sql.Timestamp.from(saved.createdAt()),
                JsonCodec.toJson(saved.prospect()),
                saved.outreachStrategy().map(JsonCodec::toJson).orElse(null));
    }
}
