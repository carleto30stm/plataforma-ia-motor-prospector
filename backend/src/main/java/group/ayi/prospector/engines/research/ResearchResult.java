package group.ayi.prospector.engines.research;

import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.research.ResearchReport;

/**
 * The Research Engine's output: the report (which holds the evidence) and the company
 * profile derived from it.
 */
public record ResearchResult(ResearchReport report, CompanyProfile companyProfile) {
}
