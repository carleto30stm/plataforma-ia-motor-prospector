package group.ayi.prospector.domain.knowledge;

/**
 * The ideal company size as an employee range (e.g. 2-18). Derived knowledge.
 *
 * <p>Never a hard Discovery filter: size is estimated from evidence in Research, expressed
 * as a hypothesis in Reasoning and weighted in Scoring (see docs/domain-model.md).
 */
public record CompanySizeRange(int minEmployees, int maxEmployees) {

    public CompanySizeRange {
        if (minEmployees < 0 || maxEmployees < minEmployees) {
            throw new IllegalArgumentException(
                    "Invalid size range: " + minEmployees + "-" + maxEmployees);
        }
    }
}
