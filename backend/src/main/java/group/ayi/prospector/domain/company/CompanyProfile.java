package group.ayi.prospector.domain.company;

import java.util.List;
import java.util.Objects;

/**
 * Structured, investigated representation of a company, derived from its Research Report.
 *
 * <p>Keeps the raw {@code Company} identity clean. Each attribute is traceable to its
 * supporting evidence.
 */
public record CompanyProfile(String companyName, List<CompanyAttribute> attributes) {

    public CompanyProfile {
        Objects.requireNonNull(companyName, "companyName");
        attributes = List.copyOf(attributes == null ? List.of() : attributes);
    }
}
