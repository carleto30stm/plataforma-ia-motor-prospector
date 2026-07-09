package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.provider.SearchProvider;
import group.ayi.prospector.engines.discovery.DiscoveryEngine;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the Discovery Engine (a plain POJO) into the Spring context. */
@Configuration
public class DiscoveryConfiguration {

    @Bean
    public DiscoveryEngine discoveryEngine(SearchProvider searchProvider) {
        return new DiscoveryEngine(searchProvider);
    }
}
