package group.ayi.prospector.domain.company;

import java.util.Objects;

/**
 * A candidate company: raw identity only.
 *
 * <p>Produced by the Discovery Engine. Carries no research or judgement — it stays clean;
 * investigated characteristics live in {@link CompanyProfile}.
 */
public record Company(String name, String website, String location) {

    public Company {
        Objects.requireNonNull(name, "name");
        website = website == null ? "" : website;
        location = location == null ? "" : location;
    }
}
