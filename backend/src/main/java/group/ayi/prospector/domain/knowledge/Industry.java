package group.ayi.prospector.domain.knowledge;

import java.util.Objects;

/** A target sector where the product makes sense. Derived knowledge. */
public record Industry(String name) {

    public Industry {
        Objects.requireNonNull(name, "name");
    }
}
