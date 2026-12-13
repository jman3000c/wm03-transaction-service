package za.co.mindworx.wm03.domain;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * Composite primary key of {@code fraud_alert_rule} (alert_id, rule_id).
 *
 * @author MANDLA_JIANE
 */
@Embeddable
public class FraudAlertRuleId implements Serializable {

    private static final long serialVersionUID = 1L;

    /** The alert part of the key. */
    @Column(name = "alert_id")
    private Long alertId;

    /** The rule part of the key. */
    @Column(name = "rule_id")
    private Short ruleId;

    /** Required by JPA. Hibernate fills both parts from the alert and rule when the row is saved. */
    protected FraudAlertRuleId() {
    }

    /**
     * Returns the alert part of the key.
     *
     * @return the alert part of the key
     */
    public Long getAlertId() {
        return alertId;
    }

    /**
     * Returns the rule part of the key.
     *
     * @return the rule part of the key
     */
    public Short getRuleId() {
        return ruleId;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof FraudAlertRuleId that)) {
            return false;
        }
        return Objects.equals(alertId, that.alertId) && Objects.equals(ruleId, that.ruleId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(alertId, ruleId);
    }
}
