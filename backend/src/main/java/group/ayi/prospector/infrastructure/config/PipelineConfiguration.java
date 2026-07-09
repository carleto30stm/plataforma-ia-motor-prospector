package group.ayi.prospector.infrastructure.config;

import group.ayi.prospector.domain.knowledge.KnowledgeBaseRepository;
import group.ayi.prospector.engines.discovery.DiscoveryEngine;
import group.ayi.prospector.engines.ingestion.IngestionEngine;
import group.ayi.prospector.engines.knowledge.KnowledgeEngine;
import group.ayi.prospector.engines.reasoning.ReasoningEngine;
import group.ayi.prospector.engines.research.ResearchEngine;
import group.ayi.prospector.engines.scoring.ScoringEngine;
import group.ayi.prospector.pipeline.ProspectingPipeline;
import group.ayi.prospector.pipeline.ProspectingRunRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires the pipeline orchestrator with every Engine bean and the persistence ports. */
@Configuration
public class PipelineConfiguration {

    @Bean
    public ProspectingPipeline prospectingPipeline(IngestionEngine ingestion, KnowledgeEngine knowledge,
                                                    DiscoveryEngine discovery, ResearchEngine research,
                                                    ReasoningEngine reasoning, ScoringEngine scoring,
                                                    KnowledgeBaseRepository knowledgeBases,
                                                    ProspectingRunRepository runs) {
        return new ProspectingPipeline(ingestion, knowledge, discovery, research, reasoning, scoring,
                knowledgeBases, runs);
    }
}
