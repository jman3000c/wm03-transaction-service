package za.co.mindworx.wm03.service;

/**
 * A request that is well formed but breaks a business rule. Returned as 422 Unprocessable Content.
 *
 * @author MANDLA_JIANE
 */
public class BusinessRuleException extends RuntimeException {

    private final ErrorCode code;

    /**
     * @param code    the error code returned to the client
     * @param message a short explanation that is safe to show to the client
     */
    public BusinessRuleException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    /** @return the error code returned to the client */
    public ErrorCode getCode() {
        return code;
    }
}
