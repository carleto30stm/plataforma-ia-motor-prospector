package group.ayi.prospector.infrastructure.persistence;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyAttribute;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.knowledge.Section;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.Hypothesis;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.research.Evidence;
import group.ayi.prospector.domain.scoring.Affinity;
import group.ayi.prospector.domain.scoring.Priority;
import group.ayi.prospector.domain.scoring.ScoreContribution;
import group.ayi.prospector.domain.shared.SourceKind;
import group.ayi.prospector.domain.shared.SourceRef;
import group.ayi.prospector.domain.workspace.Workspace;
import group.ayi.prospector.pipeline.ProspectAssessment;
import group.ayi.prospector.pipeline.ProspectingResult;
import group.ayi.prospector.pipeline.ProspectingRun;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Round-trip proof: the full explainable chain (Company → Profile → Reasoning → Evidence →
 * Affinity) survives persistence identically. Plain JUnit, in-memory H2, no Spring context.
 */
class JdbcPersistenceTest {

    private static JdbcTemplate jdbc;

    @BeforeAll
    static void setUp() throws SQLException {
        JdbcDataSource ds = new JdbcDataSource();
        ds.setURL("jdbc:h2:mem:roundtrip;DB_CLOSE_DELAY=-1");
        try (Connection connection = ds.getConnection()) {
            ScriptUtils.executeSqlScript(connection, new ClassPathResource("schema.sql"));
        }
        jdbc = new JdbcTemplate(ds);
    }

    @Test
    void workspaceRoundTrip() {
        JdbcWorkspaceRepository workspaces = new JdbcWorkspaceRepository(jdbc);
        Workspace workspace = new Workspace("ws-1", "carlos@ayi.group", "MES prospecting");

        workspaces.save(workspace);

        assertEquals(workspace, workspaces.findById("ws-1").orElseThrow());
        assertTrue(workspaces.findById("nope").isEmpty());
    }

    @Test
    void findAllListsWorkspacesOrderedByName() {
        JdbcWorkspaceRepository workspaces = new JdbcWorkspaceRepository(jdbc);
        workspaces.save(new Workspace("ws-b", "carlos@ayi.group", "Beta"));
        workspaces.save(new Workspace("ws-a", "carlos@ayi.group", "Alfa"));

        List<Workspace> all = workspaces.findAll();

        int alfa = all.indexOf(workspaces.findById("ws-a").orElseThrow());
        int beta = all.indexOf(workspaces.findById("ws-b").orElseThrow());
        assertTrue(alfa >= 0 && beta >= 0 && alfa < beta);
    }

    @Test
    void knowledgeBaseRoundTrip() {
        JdbcKnowledgeBaseRepository knowledgeBases = new JdbcKnowledgeBaseRepository(jdbc);
        SourceRef source = new SourceRef(SourceKind.UPLOAD, "pitch.md", Instant.parse("2026-07-06T10:00:00Z"));
        KnowledgeBase knowledgeBase = new KnowledgeBase("ws-2", List.of(
                new ParsedDocument("We sell an MES.", List.of(new Section("Intro", "We sell an MES.")), source)));

        knowledgeBases.save(knowledgeBase);

        assertEquals(knowledgeBase, knowledgeBases.findByWorkspace("ws-2").orElseThrow());

        // Saving again replaces, never duplicates.
        KnowledgeBase replaced = new KnowledgeBase("ws-2", List.of());
        knowledgeBases.save(replaced);
        assertEquals(replaced, knowledgeBases.findByWorkspace("ws-2").orElseThrow());
    }

    @Test
    void prospectingRunRoundTripKeepsFullExplainableChain() {
        JdbcProspectingRunRepository runs = new JdbcProspectingRunRepository(jdbc);

        SourceRef source = new SourceRef(SourceKind.URL, "https://acme.com", Instant.parse("2026-07-06T10:00:00Z"));
        Evidence evidence = new Evidence("Mentions its own production lines", source);
        IdealCustomerProfile icp = new IdealCustomerProfile(
                List.of(new Industry("Food Manufacturing")),
                List.of(new BuyerPersona("Plant Manager", "runs the plant")),
                List.of(new Pain("Lack of traceability")),
                List.of("has production lines"),
                List.of("Argentina"),
                java.util.Optional.of(new group.ayi.prospector.domain.knowledge.CompanySizeRange(2, 18)));
        CompanyProfile profile = new CompanyProfile("Acme Foods",
                List.of(new CompanyAttribute("production", "Own lines", List.of(evidence))));
        ReasoningSession session = new ReasoningSession(icp, profile,
                List.of(new Hypothesis("Likely needs traceability", Confidence.HIGH, List.of(evidence))),
                "Strong fit on production.");
        Affinity affinity = new Affinity(30, Priority.MEDIUM, Confidence.HIGH,
                List.of(new ScoreContribution("Likely needs traceability", Confidence.HIGH, 30, 1)));
        ProspectingResult result = new ProspectingResult(icp, List.of(new ProspectAssessment(
                new Company("Acme Foods", "acme.com", ""), profile, session, affinity)));

        ProspectingRun saved = runs.save("ws-3", result);

        ProspectingRun loaded = runs.findById("ws-3", saved.id()).orElseThrow();
        assertEquals(result, loaded.result());
        assertEquals(List.of(loaded), runs.findByWorkspace("ws-3"));

        // Runs never leak across workspaces.
        assertTrue(runs.findById("other-ws", saved.id()).isEmpty());
        assertTrue(runs.findByWorkspace("other-ws").isEmpty());
    }
}
