package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.KnowledgeBaseRepository;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.Optional;

/** SQL-backed {@link KnowledgeBaseRepository}: one JSON document per Workspace. */
public class JdbcKnowledgeBaseRepository implements KnowledgeBaseRepository {

    private final JdbcTemplate jdbc;

    public JdbcKnowledgeBaseRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void save(KnowledgeBase knowledgeBase) {
        jdbc.update("MERGE INTO knowledge_base (workspace_id, content) KEY (workspace_id) VALUES (?, ?)",
                knowledgeBase.workspaceId(), JsonCodec.toJson(knowledgeBase));
    }

    @Override
    public Optional<KnowledgeBase> findByWorkspace(String workspaceId) {
        return jdbc.query("SELECT content FROM knowledge_base WHERE workspace_id = ?",
                        (rs, i) -> JsonCodec.fromJson(rs.getString("content"), KnowledgeBase.class),
                        workspaceId)
                .stream().findFirst();
    }
}
