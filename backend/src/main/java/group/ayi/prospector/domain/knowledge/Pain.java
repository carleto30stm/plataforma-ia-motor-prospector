package group.ayi.prospector.domain.knowledge;

import java.util.Objects;

/** A problem or need the user's product addresses. Derived knowledge. */
public record Pain(String description) {

    public Pain {
        Objects.requireNonNull(description, "description");
    }
}
