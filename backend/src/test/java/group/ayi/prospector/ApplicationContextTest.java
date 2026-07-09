package group.ayi.prospector;

import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Smoke test: the Spring context wires end to end (Anthropic client, LLMProvider adapter,
 * Ingestion and Knowledge Engines, controller) with no API key present.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ApplicationContextTest {

    @Autowired
    private KnowledgeEngine knowledgeEngine;

    @Test
    void contextLoadsAndWiresTheKnowledgeEngine() {
        assertNotNull(knowledgeEngine);
    }
}
