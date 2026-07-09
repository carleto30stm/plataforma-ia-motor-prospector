package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the Knowledge Engine (a plain POJO) into the Spring context with the available
 * {@link LLMProvider}.
 */
@Configuration
public class KnowledgeConfiguration {

    @Bean
    public KnowledgeEngine knowledgeEngine(LLMProvider llm) {
        return new KnowledgeEngine(llm);
    }
}
