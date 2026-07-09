package group.ayi.prospector.engines.outreach;

import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.outreach.OutreachChannel;
import group.ayi.prospector.domain.outreach.OutreachStrategy;
import group.ayi.prospector.domain.prospect.Prospect;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmParameters;
import group.ayi.prospector.domain.provider.LlmRequest;
import group.ayi.prospector.domain.reasoning.Hypothesis;

import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Outreach Engine.
 *
 * <p>Answers: "How should we start the conversation?"
 *
 * <p>Produces a first-contact {@link OutreachStrategy} for a {@link Prospect}: the best
 * channel, an initial message and commercial arguments. It does not automate sales. Plain
 * Java, no framework dependency.
 */
public class OutreachEngine {

    private static final String INSTRUCTIONS = """
            You recommend how to start the first commercial conversation with a prospect.
            You do NOT automate sales — you suggest the opening move.
            Choose the best initial channel: EMAIL, LINKEDIN, CALL or DEMO.
            Write a short, specific initial message for this company, grounded in why it fits
            (the hypotheses) and the pains the product addresses. Also list the key commercial
            arguments. Be specific to this company; do not invent facts.""";

    private final LLMProvider llm;

    public OutreachEngine(LLMProvider llm) {
        this.llm = Objects.requireNonNull(llm, "llm");
    }

    public OutreachStrategy strategize(Prospect prospect) {
        Objects.requireNonNull(prospect, "prospect");

        LlmRequest request = new LlmRequest(
                INSTRUCTIONS, List.of(ContextBlock.of(render(prospect))), LlmParameters.deterministic());
        OutreachExtraction extraction = llm.complete(request, OutreachExtraction.class);

        return new OutreachStrategy(
                parseChannel(extraction.channel()),
                extraction.message() == null ? "" : extraction.message(),
                extraction.arguments());
    }

    private String render(Prospect prospect) {
        IdealCustomerProfile icp = prospect.reasoning().idealCustomerProfile();
        StringBuilder builder = new StringBuilder("Company: ").append(prospect.company().name());
        if (!prospect.company().website().isBlank()) {
            builder.append(" (").append(prospect.company().website()).append(")");
        }
        builder.append("\nAffinity: ").append(prospect.affinity().score())
                .append(" (priority ").append(prospect.affinity().priority()).append(")\n");
        builder.append("Pains our product addresses: ")
                .append(icp.painsAddressed().stream().map(Pain::description).collect(Collectors.joining("; "))).append("\n");
        builder.append("Who to reach (buyer personas): ")
                .append(icp.buyerPersonas().stream().map(BuyerPersona::role).collect(Collectors.joining(", "))).append("\n");
        builder.append("Why this company fits:\n");
        for (Hypothesis hypothesis : prospect.reasoning().hypotheses()) {
            builder.append("- ").append(hypothesis.statement())
                    .append(" (").append(hypothesis.confidence()).append(")\n");
        }
        return builder.toString();
    }

    private OutreachChannel parseChannel(String value) {
        if (value == null) {
            return OutreachChannel.EMAIL;
        }
        try {
            return OutreachChannel.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return OutreachChannel.EMAIL;
        }
    }
}
