package za.co.mindworx.wm03.domain;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/**
 * One rule broken by an alert, with the value that was measured ({@code fraud_alert_rule} junction
 * table, US-11).
 *
 * @author MANDLA_JIANE
 */
@Entity
@Table(name = "fraud_alert_rule")
public class FraudAlertRule {

    @EmbeddedId
    private FraudAlertRuleId id = new FraudAlertRuleId();

    @MapsId("alertId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "alert_id")
    private FraudAlert alert;

    @MapsId("ruleId")
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rule_id")
    private FraudRule rule;

    @Column(name = "observed_value", precision = 15, scale = 2)
    private BigDecimal observedValue;

    /** Required by JPA. */
    protected FraudAlertRule() {
    }

    /**
     * Created through {@link FraudAlert#addBrokenRule(FraudRule, BigDecimal)} only.
     *
     * @param alert         the owning alert
     * @param rule          the broken rule
     * @param observedValue the measured value
     */
    FraudAlertRule(FraudAlert alert, FraudRule rule, BigDecimal observedValue) {
        this.alert = alert;
        this.rule = rule;
        this.observedValue = observedValue;
    }

    /**
     * Returns the composite key.
     *
     * @return the composite key
     */
    public FraudAlertRuleId getId() {
        return id;
    }

    /**
     * Returns the owning alert.
     *
     * @return the owning alert
     */
    public FraudAlert getAlert() {
        return alert;
    }

    /**
     * Returns the broken rule.
     *
     * @return the broken rule
     */
    public FraudRule getRule() {
        return rule;
    }

    /**
     * Returns the measured value, see {@code RuleBreach} for what it means per rule.
     *
     * @return the measured value, see {@code RuleBreach} for what it means per rule
     */
    public BigDecimal getObservedValue() {
        return observedValue;
    }
}
