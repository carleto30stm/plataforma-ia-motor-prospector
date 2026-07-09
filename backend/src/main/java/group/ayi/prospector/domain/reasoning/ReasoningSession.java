package group.ayi.prospector.domain.reasoning;

import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;

import java.util.List;
import java.util.Objects;

/**
 * The unit of reasoning: compares an Ideal Customer Profile with a Company Profile and
 * captures the hypotheses produced and the overall explanation.
 *
 * <p>It reasons; it does not assign a score. Affinity is the Scoring Engine's job.
 */
public record ReasoningSession(
        IdealCustomerProfile idealCustomerProfile,
        CompanyProfile companyProfile,
        List<Hypothesis> hypotheses,
        String explanation) {

    public ReasoningSession {
        Objects.requireNonNull(idealCustomerProfile, "idealCustomerProfile");
        Objects.requireNonNull(companyProfile, "companyProfile");
        Objects.requireNonNull(explanation, "explanation");
        hypotheses = List.copyOf(hypotheses == null ? List.of() : hypotheses);
    }
}
