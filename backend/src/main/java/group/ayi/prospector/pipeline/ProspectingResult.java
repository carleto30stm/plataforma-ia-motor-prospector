package group.ayi.prospector.pipeline;

import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;

import java.util.List;

/**
 * The pipeline's output: the ideal customer profile the run was based on, and the assessed
 * companies ranked by affinity.
 */
public record ProspectingResult(IdealCustomerProfile idealCustomerProfile, List<ProspectAssessment> assessments) {
}
