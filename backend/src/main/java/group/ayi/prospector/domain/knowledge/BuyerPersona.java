package group.ayi.prospector.domain.knowledge;

import java.util.Objects;

/** A role or person that decides the purchase. Derived knowledge. */
public record BuyerPersona(String role, String description) {

    public BuyerPersona {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(description, "description");
    }
}
