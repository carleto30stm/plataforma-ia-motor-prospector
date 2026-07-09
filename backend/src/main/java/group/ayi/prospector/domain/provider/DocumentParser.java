package group.ayi.prospector.domain.provider;

import group.ayi.prospector.domain.knowledge.ParsedDocument;
import group.ayi.prospector.domain.knowledge.RawDocument;
import group.ayi.prospector.domain.shared.DocumentType;

/**
 * Provider interface (port): converts a raw document into normalized content.
 *
 * <p>Belongs to the domain. Implementations live in infrastructure (in-process or a
 * remote Worker) and are replaceable without touching the domain. See docs/contracts.md.
 */
public interface DocumentParser {

    boolean supports(DocumentType type);

    ParsedDocument parse(RawDocument document);
}
