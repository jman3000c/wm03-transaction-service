package za.co.mindworx.wm03.domain;

/**
 * The values allowed by the {@code ck_fraud_alert_status} check constraint on {@code fraud_alert}.
 *
 * @author MANDLA_JIANE
 */
public enum AlertStatus {

    /** Raised automatically, nobody is working on it yet. */
    OPEN,

    /** Assigned to a fraud analyst (US-13). */
    INVESTIGATING,

    /** Closed, the transaction was fraud (US-14). */
    CLOSED_FRAUD,

    /** Closed, the transaction was genuine (US-14). */
    CLOSED_FALSE_POSITIVE;

    /**
     * Returns true for the two closed outcomes.
     *
     * @return true for the two closed outcomes
     */
    public boolean isClosed() {
        return this == CLOSED_FRAUD || this == CLOSED_FALSE_POSITIVE;
    }
}
