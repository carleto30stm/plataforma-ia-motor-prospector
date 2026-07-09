package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.domain.workspace.Workspace;
import group.ayi.prospector.domain.workspace.WorkspaceRepository;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Optional;

/** SQL-backed {@link WorkspaceRepository}. */
public class JdbcWorkspaceRepository implements WorkspaceRepository {

    private final JdbcTemplate jdbc;

    public JdbcWorkspaceRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Workspace save(Workspace workspace) {
        jdbc.update("MERGE INTO workspace (id, owner, name) KEY (id) VALUES (?, ?, ?)",
                workspace.id(), workspace.owner(), workspace.name());
        return workspace;
    }

    @Override
    public Optional<Workspace> findById(String id) {
        return jdbc.query("SELECT id, owner, name FROM workspace WHERE id = ?",
                        (rs, i) -> new Workspace(rs.getString("id"), rs.getString("owner"), rs.getString("name")),
                        id)
                .stream().findFirst();
    }

    @Override
    public List<Workspace> findAll() {
        return jdbc.query("SELECT id, owner, name FROM workspace ORDER BY name",
                (rs, i) -> new Workspace(rs.getString("id"), rs.getString("owner"), rs.getString("name")));
    }
}
