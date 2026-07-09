package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.engines.research.ResearchEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

/** Wires the Research Engine (a plain POJO) into the Spring context. */
@Configuration
public class ResearchConfiguration {

    @Bean
    public ResearchEngine researchEngine(SearchProvider searchProvider, LLMProvider llm) {
        return new ResearchEngine(searchProvider, llm, Clock.systemUTC());
    }
}
