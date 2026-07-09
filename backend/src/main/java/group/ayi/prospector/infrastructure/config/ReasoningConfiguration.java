package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.engines.reasoning.ReasoningEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the Reasoning Engine (a plain POJO) into the Spring context. */
@Configuration
public class ReasoningConfiguration {

    @Bean
    public ReasoningEngine reasoningEngine(LLMProvider llm) {
        return new ReasoningEngine(llm);
    }
}
