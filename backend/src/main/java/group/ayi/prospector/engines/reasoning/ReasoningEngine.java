package group.ayi.prospector.engines.reasoning;

import group.ayi.prospector.domain.company.CompanyAttribute;
import group.ayi.prospector.domain.company.CompanyProfile;
import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmParameters;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.reasoning.Confidence;
import group.ayi.prospector.domain.reasoning.Hypothesis;
import group.ayi.prospector.domain.reasoning.ReasoningSession;
import group.ayi.prospector.domain.research.Evidence;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Reasoning Engine.
 *
 * <p>Answers: "What problems is this company likely experiencing, and how compatible is it?"
 *
 * <p>Compares an {@link IdealCustomerProfile} with a {@link CompanyProfile} and produces a
 * {@link ReasoningSession} of explainable hypotheses. It reasons; it does not assign a score.
 * Plain Java, no framework dependency.
 */
public class ReasoningEngine {

    private static final String INSTRUCTIONS = """
            You compare an ideal customer profile with what we know about a specific company.
            Produce hypotheses about how compatible the company is with the product.
            You reason; you do NOT assign a numeric score.
            Each hypothesis must have:
            - a clear statement,
            - a confidence level: LOW, MEDIUM, or HIGH,
            - the indices of the company evidence that supports it (the numbers in brackets).
            Base every hypothesis only on the provided information. If the supporting evidence
            is weak or indirect, lower the confidence. Also provide a short overall explanation
            of your reasoning.""";

    private final LLMProvider llm;

    public ReasoningEngine(LLMProvider llm) {
        this.llm = Objects.requireNonNull(llm, "llm");
    }

    public ReasoningSession reason(IdealCustomerProfile idealCustomerProfile, CompanyProfile companyProfile) {
        Objects.requireNonNull(idealCustomerProfile, "idealCustomerProfile");
        Objects.requireNonNull(companyProfile, "companyProfile");

        List<Evidence> evidence = collectEvidence(companyProfile);
        LlmRequest request = new LlmRequest(
                INSTRUCTIONS,
                List.of(
                        ContextBlock.of(renderIdealCustomerProfile(idealCustomerProfile)),
                        ContextBlock.of(renderCompanyProfile(companyProfile, evidence))),
                LlmParameters.deterministic());

        ReasoningExtraction extraction = llm.complete(request, ReasoningExtraction.class);

        return new ReasoningSession(
                idealCustomerProfile,
                companyProfile,
                toHypotheses(extraction, evidence),
                extraction.explanation() == null ? "" : extraction.explanation());
    }

    private List<Evidence> collectEvidence(CompanyProfile profile) {
        return profile.attributes().stream()
                .flatMap(attribute -> attribute.evidence().stream())
                .toList();
    }

    private String renderIdealCustomerProfile(IdealCustomerProfile icp) {
        return "Ideal Customer Profile\n"
                + "Target industries: " + icp.targetIndustries().stream().map(Industry::name).collect(Collectors.joining(", ")) + "\n"
                + "Buyer personas: " + icp.buyerPersonas().stream().map(BuyerPersona::role).collect(Collectors.joining(", ")) + "\n"
                + "Pains addressed: " + icp.painsAddressed().stream().map(Pain::description).collect(Collectors.joining("; ")) + "\n"
                + "Affinity signals: " + String.join("; ", icp.affinitySignals()) + "\n"
                + "Target locations: " + (icp.targetLocations().isEmpty() ? "unspecified" : String.join(", ", icp.targetLocations())) + "\n"
                + "Target company size: " + icp.companySize()
                        .map(size -> size.minEmployees() + "-" + size.maxEmployees() + " employees")
                        .orElse("unspecified");
    }

    private String renderCompanyProfile(CompanyProfile profile, List<Evidence> evidence) {
        StringBuilder builder = new StringBuilder("Company Profile: ").append(profile.companyName()).append("\n\nAttributes:\n");
        for (CompanyAttribute attribute : profile.attributes()) {
            builder.append("- ").append(attribute.name()).append(": ").append(attribute.value()).append("\n");
        }
        builder.append("\nEvidence (cite by index):\n");
        for (int i = 0; i < evidence.size(); i++) {
            Evidence item = evidence.get(i);
            builder.append("[").append(i).append("] ").append(item.content())
                    .append(" (source: ").append(item.source().ref()).append(")\n");
        }
        return builder.toString();
    }

    private List<Hypothesis> toHypotheses(ReasoningExtraction extraction, List<Evidence> evidence) {
        List<HypothesisExtraction> raw = extraction.hypotheses() == null ? List.of() : extraction.hypotheses();
        List<Hypothesis> hypotheses = new ArrayList<>(raw.size());
        for (HypothesisExtraction item : raw) {
            hypotheses.add(new Hypothesis(item.statement(), parseConfidence(item.confidence()), resolve(item.evidenceIndices(), evidence)));
        }
        return hypotheses;
    }

    private List<Evidence> resolve(List<Integer> indices, List<Evidence> evidence) {
        if (indices == null) {
            return List.of();
        }
        List<Evidence> resolved = new ArrayList<>();
        for (Integer index : indices) {
            if (index != null && index >= 0 && index < evidence.size()) {
                resolved.add(evidence.get(index));
            }
        }
        return resolved;
    }

    private Confidence parseConfidence(String value) {
        if (value == null) {
            return Confidence.MEDIUM;
        }
        try {
            return Confidence.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return Confidence.MEDIUM;
        }
    }
}
