package za.co.mindworx.wm03.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/**
 * An alert raised for a flagged transaction ({@code fraud_alert} table, EP-03). There is at most
 * one alert per transaction (unique key, mentor feedback M-05 in WM02).
 *
 * <p>The {@code wm03_app} role may only UPDATE alert_status, assigned_to and resolved_at
 * (script 05). The other columns are marked {@code updatable = false} so Hibernate never puts them
 * in an UPDATE statement, which the database would refuse.</p>
 *
 * @author MANDLA_JIANE
 */
@Entity
@Table(name = "fraud_alert")
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "alert_id")
    private Long alertId;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_id", nullable = false, updatable = false)
    private BankTransaction transaction;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "assigned_to")
    private AppUser assignedTo;

    @Enumerated(EnumType.STRING)
    @Column(name = "alert_status", nullable = false, length = 25)
    private AlertStatus alertStatus;

    @Column(name = "raised_at", nullable = false, updatable = false)
    private LocalDateTime raisedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @OneToMany(mappedBy = "alert", cascade = CascadeType.PERSIST)
    @OrderBy("id.ruleId")
    private List<FraudAlertRule> brokenRules = new ArrayList<>();

    /** Required by JPA. */
    protected FraudAlert() {
    }

    /**
     * Opens a new alert. Add the broken rules with {@link #addBrokenRule(FraudRule, BigDecimal)}
     * before saving, they are saved with the alert.
     *
     * @param transaction the flagged transaction
     * @param raisedAt    when the alert was raised
     */
    public FraudAlert(BankTransaction transaction, LocalDateTime raisedAt) {
        this.transaction = transaction;
        this.raisedAt = raisedAt;
        this.alertStatus = AlertStatus.OPEN;
    }

    /**
     * Records one broken rule on the alert.
     *
     * @param rule          the rule, a reference is enough
     * @param observedValue the measured value
     */
    public void addBrokenRule(FraudRule rule, BigDecimal observedValue) {
        brokenRules.add(new FraudAlertRule(this, rule, observedValue));
    }

    /**
     * Gives the alert to an analyst and moves it to INVESTIGATING (US-13). The service checks the
     * alert is not closed and the user is a fraud analyst first.
     *
     * @param analyst the analyst
     */
    public void assignTo(AppUser analyst) {
        this.assignedTo = analyst;
        this.alertStatus = AlertStatus.INVESTIGATING;
    }

    /**
     * Closes the alert with an outcome (US-14). The service checks it is not already closed.
     *
     * @param outcome    CLOSED_FRAUD or CLOSED_FALSE_POSITIVE
     * @param resolvedAt when it was closed
     */
    public void close(AlertStatus outcome, LocalDateTime resolvedAt) {
        this.alertStatus = outcome;
        this.resolvedAt = resolvedAt;
    }

    /**
     * Returns the surrogate key, null until saved.
     *
     * @return the surrogate key, null until saved
     */
    public Long getAlertId() {
        return alertId;
    }

    /**
     * Returns the flagged transaction.
     *
     * @return the flagged transaction
     */
    public BankTransaction getTransaction() {
        return transaction;
    }

    /**
     * Returns the analyst working the alert, null while OPEN.
     *
     * @return the analyst working the alert, null while OPEN
     */
    public AppUser getAssignedTo() {
        return assignedTo;
    }

    /**
     * Returns the current status.
     *
     * @return the current status
     */
    public AlertStatus getAlertStatus() {
        return alertStatus;
    }

    /**
     * Returns when the alert was raised.
     *
     * @return when the alert was raised
     */
    public LocalDateTime getRaisedAt() {
        return raisedAt;
    }

    /**
     * Returns when the alert was closed, null while it is open.
     *
     * @return when the alert was closed, null while it is open
     */
    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    /**
     * Returns the broken rules in rule id order, read only.
     *
     * @return the broken rules in rule id order, read only
     */
    public List<FraudAlertRule> getBrokenRules() {
        return Collections.unmodifiableList(brokenRules);
    }
}
