package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.knowledge.KnowledgeBaseRepository;
import group.ayi.prospector.domain.workspace.WorkspaceRepository;
import group.ayi.prospector.infrastructure.persistence.JdbcKnowledgeBaseRepository;
import group.ayi.prospector.infrastructure.persistence.JdbcProspectRepository;
import group.ayi.prospector.infrastructure.persistence.JdbcProspectingRunRepository;
import group.ayi.prospector.infrastructure.persistence.JdbcWorkspaceRepository;
import group.ayi.prospector.pipeline.ProspectRepository;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

/** Wires the domain persistence ports to their SQL implementations. */
@Configuration
public class PersistenceConfiguration {

    @Bean
    public WorkspaceRepository workspaceRepository(JdbcTemplate jdbc) {
        return new JdbcWorkspaceRepository(jdbc);
    }

    @Bean
    public KnowledgeBaseRepository knowledgeBaseRepository(JdbcTemplate jdbc) {
        return new JdbcKnowledgeBaseRepository(jdbc);
    }

    @Bean
    public ProspectingRunRepository prospectingRunRepository(JdbcTemplate jdbc) {
        return new JdbcProspectingRunRepository(jdbc);
    }

    @Bean
    public ProspectRepository prospectRepository(JdbcTemplate jdbc) {
        return new JdbcProspectRepository(jdbc);
    }
}
