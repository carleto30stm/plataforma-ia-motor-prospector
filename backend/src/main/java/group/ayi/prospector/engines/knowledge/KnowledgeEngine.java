package group.ayi.prospector.engines.knowledge;

import group.ayi.prospector.domain.knowledge.BuyerPersona;
import group.ayi.prospector.domain.knowledge.CompanySizeRange;
import group.ayi.prospector.domain.knowledge.IdealCustomerProfile;
import group.ayi.prospector.domain.knowledge.Industry;
import group.ayi.prospector.domain.knowledge.KnowledgeBase;
import group.ayi.prospector.domain.knowledge.Pain;
import group.ayi.prospector.domain.provider.ContextBlock;
import group.ayi.prospector.domain.provider.LLMProvider;
import group.ayi.prospector.domain.provider.LlmParameters;
import group.ayi.prospector.domain.provider.LlmRequest;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Knowledge Engine.
 *
 * <p>Answers: "What does the user sell?"
 *
 * <p>Turns the source {@link KnowledgeBase} into a structured {@link IdealCustomerProfile}.
 * Its value is building the context and assembling the result; the reasoning is delegated
 * to the {@link LLMProvider}. Plain Java, no framework dependency.
 */
public class KnowledgeEngine {

    private static final String INSTRUCTIONS = """
            You are given the source knowledge a user provided about their product or service.
            From it, extract the ideal customer profile:
            - the target industries,
            - the buyer personas (role and a short description),
            - the pains the product addresses,
            - affinity signals: observable traits of a company likely to need this product,
            - the target locations (countries, regions or cities), if the knowledge states where the user sells,
            - the ideal company size as an employee range (minEmployees, maxEmployees), if stated.
            Base every element only on the provided knowledge. Do not invent facts.
            Leave locations empty and the employee range null when the knowledge does not state them.""";

    private final LLMProvider llm;

    public KnowledgeEngine(LLMProvider llm) {
        this.llm = Objects.requireNonNull(llm, "llm");
    }

    public IdealCustomerProfile understand(KnowledgeBase knowledgeBase) {
        Objects.requireNonNull(knowledgeBase, "knowledgeBase");

        LlmRequest request = new LlmRequest(INSTRUCTIONS, buildContext(knowledgeBase), LlmParameters.deterministic());
        IcpExtraction extraction = llm.complete(request, IcpExtraction.class);
        return toProfile(extraction);
    }

    private List<ContextBlock> buildContext(KnowledgeBase knowledgeBase) {
        return knowledgeBase.documents().stream()
                .map(document -> ContextBlock.of(document.text(), document.source()))
                .toList();
    }

    private IdealCustomerProfile toProfile(IcpExtraction extraction) {
        List<Industry> industries = nullSafe(extraction.industries()).stream()
                .map(Industry::new)
                .toList();
        List<BuyerPersona> personas = nullSafe(extraction.buyerPersonas()).stream()
                .map(persona -> new BuyerPersona(persona.role(), persona.description()))
                .toList();
        List<Pain> pains = nullSafe(extraction.pains()).stream()
                .map(Pain::new)
                .toList();
        return new IdealCustomerProfile(industries, personas, pains, nullSafe(extraction.affinitySignals()),
                nullSafe(extraction.targetLocations()), toSizeRange(extraction));
    }

    /** The extraction is untrusted LLM output: an incoherent range becomes "unspecified". */
    private Optional<CompanySizeRange> toSizeRange(IcpExtraction extraction) {
        Integer min = extraction.minEmployees();
        Integer max = extraction.maxEmployees();
        if (min == null || max == null || min < 0 || max < min) {
            return Optional.empty();
        }
        return Optional.of(new CompanySizeRange(min, max));
    }

    private static <T> List<T> nullSafe(List<T> list) {
        return list == null ? List.of() : list;
    }
}
