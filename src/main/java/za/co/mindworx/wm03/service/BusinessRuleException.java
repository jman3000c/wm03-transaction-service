package za.co.mindworx.wm03.service;

/**
 * A request that is well formed but breaks a business rule. Returned as 422 Unprocessable Content.
 *
 * @author MANDLA_JIANE
 */
public class BusinessRuleException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    /** The error code returned to the client. */
    private final ErrorCode code;

    /**
     * Creates the exception.
     *
     * @param code    the error code returned to the client
     * @param message a short explanation that is safe to show to the client
     */
    public BusinessRuleException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * Returns the error code returned to the client.
     *
     * @return the error code returned to the client
     */
    public ErrorCode getCode() {
        return code;
    }
}
