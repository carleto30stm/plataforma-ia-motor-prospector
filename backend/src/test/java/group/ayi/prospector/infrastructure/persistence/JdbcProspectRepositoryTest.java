package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.outreach.OutreachChannel;
import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;
import group.ayi.prospector.domain.prospect.ProspectStatus;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import group.ayi.prospector.pipeline.SavedProspect;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Round-trip proof for the "elevar a Prospect" decision: a saved decision and its outreach
 * strategy survive persistence identically, and never leak across workspaces.
 */
class JdbcProspectRepositoryTest {

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void setUp() throws SQLException {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:prospect-roundtrip;DB_CLOSE_DELAY=-1");
        try (Connection connection = ds.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("schema.sql"));
        }
        jdbc = new JdbcTemplate(ds);
    }

    private static Prospect prospect(String companyName) {
        IdealCustomerProfile icp = new IdealCustomerProfile(List.of(), List.of(), List.of(), List.of());
        ReasoningSession reasoning = new ReasoningSession(
                icp, new CompanyProfile(companyName, List.of()), List.of(), "Strong fit.");
        Affinity affinity = new Affinity(72, Priority.HIGH, Confidence.HIGH, List.of());
        return new Prospect(new Company(companyName, companyName + ".com", ""), affinity, reasoning, ProspectStatus.SAVED);
    }

    @Test
    void savedProspectRoundTripsWithoutOutreachYet() {
        JdbcProspectRepository repository = new JdbcProspectRepository(jdbc);

        SavedProspect saved = repository.save("ws-1", prospect("Acme Foods"));

        assertEquals(prospect("Acme Foods"), saved.prospect());
        assertEquals(java.util.Optional.empty(), saved.outreachStrategy());
        // H2's TIMESTAMP column truncates below microsecond precision, so compare the
        // meaningful fields rather than the round-tripped Instant against Instant.now().
        SavedProspect loaded = repository.findById("ws-1", saved.id()).orElseThrow();
        assertEquals(saved.id(), loaded.id());
        assertEquals(saved.workspaceId(), loaded.workspaceId());
        assertEquals(saved.prospect(), loaded.prospect());
        assertEquals(saved.outreachStrategy(), loaded.outreachStrategy());
    }

    @Test
    void attachOutreachStrategyPersistsAlongsideTheDecision() {
        JdbcProspectRepository repository = new JdbcProspectRepository(jdbc);
        SavedProspect saved = repository.save("ws-2", prospect("Beta Textiles"));
        OutreachStrategy strategy = new OutreachStrategy(
                OutreachChannel.LINKEDIN, "Hi, noticed you run your own production...", List.of("Lot traceability"));

        SavedProspect updated = repository.attachOutreachStrategy("ws-2", saved.id(), strategy);

        assertEquals(strategy, updated.outreachStrategy().orElseThrow());
        assertEquals(strategy, repository.findById("ws-2", saved.id()).orElseThrow().outreachStrategy().orElseThrow());
    }

    @Test
    void findByWorkspaceNeverLeaksAcrossWorkspaces() {
        JdbcProspectRepository repository = new JdbcProspectRepository(jdbc);
        repository.save("ws-3", prospect("Gamma Metals"));

        List<SavedProspect> otherWorkspace = repository.findByWorkspace("ws-4");

        assertTrue(otherWorkspace.isEmpty());
        assertEquals(1, repository.findByWorkspace("ws-3").size());
    }
}
