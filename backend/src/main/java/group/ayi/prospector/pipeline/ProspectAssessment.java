package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.company.Company;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.scoring.Affinity;

/**
 * The explainable recommendation for one company: what it is, what we learned, why it fits
 * (reasoning) and how strongly (affinity). Not yet a Prospect — that is the user's decision.
 */
public record ProspectAssessment(
        Company company,
        CompanyProfile companyProfile,
        ReasoningSession reasoning,
        Affinity affinity) {
}
