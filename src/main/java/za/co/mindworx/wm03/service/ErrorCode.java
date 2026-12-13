package za.co.mindworx.wm03.service;

/**
 * Machine readable error codes returned in the {@code code} field of every error body.
 *
 * <p>Codes are part of the API contract with channel systems, so existing names must not change.</p>
 *
 * @author MANDLA_JIANE
 */
public enum ErrorCode {

    /** 400, one or more request fields failed Bean Validation (US-02). */
    VALIDATION_FAILED,

    /** 400, the body is missing or is not valid JSON (US-16). */
    MALFORMED_REQUEST,

    /** 404, no endpoint has the URL (US-16). */
    NOT_FOUND,

    /** 405, the endpoint exists but not for the HTTP method used (US-16). */
    METHOD_NOT_ALLOWED,

    /** 415, the body is not sent as application/json (US-16). */
    UNSUPPORTED_MEDIA_TYPE,

    /** 500, an unexpected failure. Details go to the application log only (US-16). */
    INTERNAL_ERROR,

    /** 422, the account number does not exist (WA0101 Q-06). */
    UNKNOWN_ACCOUNT,

    /** 422, the account exists but is closed or frozen (WA0101 Q-06). */
    ACCOUNT_INACTIVE,

    /** 422, the transaction type is not in the transaction_type table. */
    UNKNOWN_TRANSACTION_TYPE,

    /** 422, the channel is not in the channel table. */
    UNKNOWN_CHANNEL,

    /** 422, the city is not in the location table. */
    UNKNOWN_CITY,

    /** 422, the type cannot come through the channel, for example ATM Withdrawal through Online Banking (Q-07). */
    INVALID_TYPE_CHANNEL,

    /** 422, the transaction date is more than the allowed tolerance ahead of server time. */
    FUTURE_DATE,

    /** 404, no transaction has the reference. */
    TRANSACTION_NOT_FOUND,

    /** 404, the account number in the path does not exist. */
    ACCOUNT_NOT_FOUND,

    /** 404, no alert has the id in the path (US-13, US-14). */
    ALERT_NOT_FOUND,

    /** 404, the username in the assign request is not in app_user (US-13). */
    USER_NOT_FOUND,

    /** 422, the user exists but does not have role FRAUD_ANALYST (US-13). */
    USER_NOT_ANALYST,

    /** 422, the alert is already closed, so it cannot be assigned or closed again (US-13, US-14). */
    ALERT_ALREADY_CLOSED
}
