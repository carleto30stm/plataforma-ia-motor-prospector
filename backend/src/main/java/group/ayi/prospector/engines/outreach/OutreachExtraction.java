package group.ayi.prospector.engines.outreach;

import java.util.List;

/**
 * The outreach recommendation as returned by the LLM. Application-layer DTO, mapped into a
 * domain {@code OutreachStrategy}.
 */
public record OutreachExtraction(String channel, String message, List<String> arguments) {
}
