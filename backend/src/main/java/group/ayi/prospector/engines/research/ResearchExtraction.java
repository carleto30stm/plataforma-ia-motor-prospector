package group.ayi.prospector.engines.research;

import java.util.List;

/**
 * Structured shape the Research Engine asks the {@code LLMProvider} to produce from the
 * gathered content. Application-layer DTO, mapped into a domain {@code CompanyProfile}.
 */
public record ResearchExtraction(String summary, List<AttributeExtraction> attributes) {
}
