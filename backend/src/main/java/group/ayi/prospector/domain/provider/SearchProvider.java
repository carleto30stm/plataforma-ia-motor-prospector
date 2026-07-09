package group.ayi.prospector.domain.provider;

import java.util.List;

/**
 * Provider interface (port): searches for information in external sources.
 *
 * <p>Belongs to the domain. Implementations live in infrastructure (in-process or a remote
 * Worker such as playwright-worker) and are replaceable without touching the domain.
 *
 * <p>It does not decide whether a company is a good prospect. Discovery uses it to find
 * companies; Research uses it to investigate them. See docs/contracts.md.
 */
public interface SearchProvider {

    boolean supports(SearchKind kind);

    List<SearchResult> search(SearchQuery query);
}
