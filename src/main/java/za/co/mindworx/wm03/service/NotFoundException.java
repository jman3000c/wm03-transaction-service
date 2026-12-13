package za.co.mindworx.wm03.service;

/**
 * The resource named in the URL does not exist. Returned as 404 Not Found.
 *
 * @author MANDLA_JIANE
 */
public class NotFoundException extends RuntimeException {

    private final ErrorCode code;

    /**
     * @param code    the error code returned to the client
     * @param message a short explanation that is safe to show to the client
     */
    public NotFoundException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    /** @return the error code returned to the client */
    public ErrorCode getCode() {
        return code;
    }
}
