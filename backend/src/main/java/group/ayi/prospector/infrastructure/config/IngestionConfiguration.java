package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.DocumentParser;
import group.ayi.prospector.engines.ingestion.IngestionEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * Wires the Ingestion Engine (a plain POJO) into the Spring context, injecting every
 * available {@link DocumentParser} implementation.
 */
@Configuration
public class IngestionConfiguration {

    @Bean
    public IngestionEngine ingestionEngine(List<DocumentParser> parsers) {
        return new IngestionEngine(parsers);
    }
}
