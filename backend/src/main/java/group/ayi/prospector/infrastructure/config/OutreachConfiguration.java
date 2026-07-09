package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.engines.outreach.OutreachEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the Outreach Engine (a plain POJO) into the Spring context. */
@Configuration
public class OutreachConfiguration {

    @Bean
    public OutreachEngine outreachEngine(LLMProvider llm) {
        return new OutreachEngine(llm);
    }
}
