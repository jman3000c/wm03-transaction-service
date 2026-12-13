package za.co.mindworx.wm03.domain;

import java.math.BigDecimal;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A fraud rule from the {@code fraud_rule} table. The fraud team switches rules on and off and
 * changes thresholds in the database, the service reads them again for every transaction (US-10).
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "fraud_rule")
public class FraudRule {

    @Id
    @Column(name = "rule_id")
    private Short ruleId;

    @Column(name = "rule_code", nullable = false, length = 20)
    private String ruleCode;

    @Column(name = "rule_name", nullable = false, length = 80)
    private String ruleName;

    @Column(name = "threshold_value", precision = 15, scale = 2)
    private BigDecimal thresholdValue;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    /** Required by JPA. */
    protected FraudRule() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Short getRuleId() {
        return ruleId;
    }

    /**
     * Returns the code that links the row to its check class, for example VEL_LIMIT.
     *
     * @return the code that links the row to its check class, for example VEL_LIMIT
     */
    public String getRuleCode() {
        return ruleCode;
    }

    /**
     * Returns a description for people.
     *
     * @return a description for people
     */
    public String getRuleName() {
        return ruleName;
    }

    /**
     * Returns the limit the rule compares against, null for rules that do not use one (LOC_MISMATCH).
     *
     * @return the limit the rule compares against, null for rules that do not use one (LOC_MISMATCH)
     */
    public BigDecimal getThresholdValue() {
        return thresholdValue;
    }

    /**
     * Returns false when the fraud team has switched the rule off.
     *
     * @return false when the fraud team has switched the rule off
     */
    public boolean isActive() {
        return active;
    }
}
