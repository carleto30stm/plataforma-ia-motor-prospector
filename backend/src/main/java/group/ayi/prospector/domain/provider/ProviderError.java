package group.ayi.prospector.domain.provider;

/**
 * A failure of an external provider, translated into a domain error.
 *
 * <p>No provider-specific (SDK) exception ever crosses into the domain. See docs/contracts.md.
 */
public class ProviderError extends RuntimeException {

    public enum Code {
        TIMEOUT,
        RATE_LIMIT,
        INVALID_INPUT,
        UNAVAILABLE,
        UNKNOWN
    }

    private final String provider;
    private final Code code;
    private final boolean retryable;

    public ProviderError(String provider, Code code, boolean retryable, String message, Throwable cause) {
        super(message, cause);
        this.provider = provider;
        this.code = code;
        this.retryable = retryable;
    }

    public String provider() {
        return provider;
    }

    public Code code() {
        return code;
    }

    public boolean retryable() {
        return retryable;
    }
}
