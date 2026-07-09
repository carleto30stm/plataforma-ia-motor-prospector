package group.ayi.prospector.engines.knowledge;

import java.util.List;

/**
 * Structured shape the Knowledge Engine asks the {@code LLMProvider} to produce from the
 * source knowledge. Application-layer DTO, mapped into the domain {@code IdealCustomerProfile}.
 */
public record IcpExtraction(
        List<String> industries,
        List<PersonaExtraction> buyerPersonas,
        List<String> pains,
        List<String> affinitySignals,
        List<String> targetLocations,
        Integer minEmployees,
        Integer maxEmployees) {
}
