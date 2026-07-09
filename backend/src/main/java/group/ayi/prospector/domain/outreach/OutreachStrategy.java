package group.ayi.prospector.domain.outreach;

import java.util.List;
import java.util.Objects;

/**
 * A recommendation for the first commercial contact with a prospect.
 *
 * <p>It does not automate sales. It suggests the best initial channel, an initial message and
 * the commercial arguments.
 */
public record OutreachStrategy(OutreachChannel channel, String message, List<String> arguments) {

    public OutreachStrategy {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(message, "message");
        arguments = List.copyOf(arguments == null ? List.of() : arguments);
    }
}
