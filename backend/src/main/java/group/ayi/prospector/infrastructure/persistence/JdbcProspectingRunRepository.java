package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.pipeline.ProspectingResult;
import group.ayi.prospector.pipeline.ProspectingRun;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** SQL-backed {@link ProspectingRunRepository}: the full result chain as one JSON document per run. */
public class JdbcProspectingRunRepository implements ProspectingRunRepository {

    private static final RowMapper<ProspectingRun> ROW = (rs, i) -> new ProspectingRun(
            rs.getString("id"),
            rs.getString("workspace_id"),
            rs.getTimestamp("created_at").toInstant(),
            JsonCodec.fromJson(rs.getString("result"), ProspectingResult.class));

    private final JdbcTemplate jdbc;

    public JdbcProspectingRunRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ProspectingRun save(String workspaceId, ProspectingResult result) {
        ProspectingRun run = new ProspectingRun(UUID.randomUUID().toString(), workspaceId, Instant.now(), result);
        jdbc.update("INSERT INTO prospecting_run (id, workspace_id, created_at, result) VALUES (?, ?, ?, ?)",
                run.id(), run.workspaceId(), java.sql.Timestamp.from(run.createdAt()), JsonCodec.toJson(result));
        return run;
    }

    @Override
    public Optional<ProspectingRun> findById(String workspaceId, String runId) {
        return jdbc.query("SELECT id, workspace_id, created_at, result FROM prospecting_run"
                        + " WHERE workspace_id = ? AND id = ?", ROW, workspaceId, runId)
                .stream().findFirst();
    }

    @Override
    public List<ProspectingRun> findByWorkspace(String workspaceId) {
        // ponytail: loads full result JSON even for listings; add a summary query if runs grow large.
        return jdbc.query("SELECT id, workspace_id, created_at, result FROM prospecting_run"
                + " WHERE workspace_id = ? ORDER BY created_at DESC", ROW, workspaceId);
    }
}
