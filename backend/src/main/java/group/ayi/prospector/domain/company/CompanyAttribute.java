package group.ayi.prospector.domain.company;

import group.ayi.prospector.domain.research.Evidence;

import java.util.List;
import java.util.Objects;

/**
 * A single characteristic of a company (e.g. "production", "raw materials"), with the
 * evidence that supports it. Keeps every attribute traceable to its source.
 */
public record CompanyAttribute(String name, String value, List<Evidence> evidence) {

    public CompanyAttribute {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(value, "value");
        evidence = List.copyOf(evidence == null ? List.of() : evidence);
    }
}
