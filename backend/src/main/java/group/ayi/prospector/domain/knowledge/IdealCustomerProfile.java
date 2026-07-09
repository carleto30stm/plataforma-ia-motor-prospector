package group.ayi.prospector.domain.knowledge;

import java.util.List;
import java.util.Optional;

/**
 * The ideal target company, derived from the user's knowledge.
 *
 * <p>Primary output of the Knowledge Engine and entry point for Discovery and Reasoning.
 * Firmographics (locations, size) guide Discovery queries; size is never a hard filter
 * (see docs/domain-model.md).
 */
public record IdealCustomerProfile(
        List<Industry> targetIndustries,
        List<BuyerPersona> buyerPersonas,
        List<Pain> painsAddressed,
        List<String> affinitySignals,
        List<String> targetLocations,
        Optional<CompanySizeRange> companySize) {

    public IdealCustomerProfile {
        targetIndustries = List.copyOf(targetIndustries == null ? List.of() : targetIndustries);
        buyerPersonas = List.copyOf(buyerPersonas == null ? List.of() : buyerPersonas);
        painsAddressed = List.copyOf(painsAddressed == null ? List.of() : painsAddressed);
        affinitySignals = List.copyOf(affinitySignals == null ? List.of() : affinitySignals);
        targetLocations = List.copyOf(targetLocations == null ? List.of() : targetLocations);
        companySize = companySize == null ? Optional.empty() : companySize;
    }

    /** Profile without firmographics. */
    public IdealCustomerProfile(List<Industry> targetIndustries, List<BuyerPersona> buyerPersonas,
                                List<Pain> painsAddressed, List<String> affinitySignals) {
        this(targetIndustries, buyerPersonas, painsAddressed, affinitySignals, List.of(), Optional.empty());
    }
}
