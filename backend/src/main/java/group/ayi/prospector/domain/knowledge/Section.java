package group.ayi.prospector.domain.knowledge;

import java.util.Objects;

/** A detected structural section within a parsed document. */
public record Section(String heading, String text) {

    public Section {
        Objects.requireNonNull(heading, "heading");
        Objects.requireNonNull(text, "text");
    }
}
