package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.engines.scoring.ScoringEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the Scoring Engine into the Spring context. It has no provider dependency — scoring
 * is deterministic domain logic.
 */
@Configuration
public class ScoringConfiguration {

    @Bean
    public ScoringEngine scoringEngine() {
        return new ScoringEngine();
    }
}
