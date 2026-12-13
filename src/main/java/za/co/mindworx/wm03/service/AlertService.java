package za.co.mindworx.wm03.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.mindworx.wm03.domain.AlertStatus;
import za.co.mindworx.wm03.domain.AppUser;
import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;
import za.co.mindworx.wm03.fraud.FraudAssessment;
import za.co.mindworx.wm03.fraud.RuleBreach;
import za.co.mindworx.wm03.repository.AppUserRepository;
import za.co.mindworx.wm03.repository.FraudAlertRepository;
import za.co.mindworx.wm03.repository.FraudRuleRepository;
import za.co.mindworx.wm03.web.dto.AlertResponse;
import za.co.mindworx.wm03.web.dto.RuleResult;

/**
 * Raises and works fraud alerts (EP-03).
 *
 * @author MANDLA_JIANE
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final FraudAlertRepository alerts;
    private final FraudRuleRepository rules;
    private final AppUserRepository users;
    private final AuditService auditService;
    private final Clock clock;

    /**
     * Creates the alert service.
     *
     * @param alerts       alert reads and writes
     * @param rules        gives rule references for the broken rule rows
     * @param users        analyst lookups
     * @param auditService writes an audit row for every new alert and status change
     * @param clock        source of raised_at and resolved_at
     */
    public AlertService(FraudAlertRepository alerts, FraudRuleRepository rules, AppUserRepository users,
            AuditService auditService, Clock clock) {
        this.alerts = alerts;
        this.rules = rules;
        this.users = users;
        this.auditService = auditService;
        this.clock = clock;
    }

    /**
     * Raises an OPEN alert for a flagged transaction with one row per broken rule (US-11). Must run
     * inside the caller's transaction, so the alert is only kept if the transaction is. Writes the
     * WARN log line that is the WM03 notification (WA0101 Q-10).
     *
     * @param transaction the saved, flagged transaction
     * @param assessment  the breaches found, at least one
     * @return the saved alert
     */
    @Transactional
    public FraudAlert raise(BankTransaction transaction, FraudAssessment assessment) {
        FraudAlert alert = new FraudAlert(transaction, now());
        for (RuleBreach breach : assessment.breaches()) {
            alert.addBrokenRule(rules.getReferenceById(breach.ruleId()), breach.observedValue());
        }
        alerts.save(alert);
        Map<String, Object> created = statusValues(alert);
        created.put("transactionReference", transaction.getTransactionId());
        created.put("rules", alert.getBrokenRules().stream().map(RuleResult::from).toList());
        auditService.record(AuditService.FRAUD_ALERT, alert.getAlertId().toString(), AuditAction.INSERT, null,
                null, created);
        log.warn("FRAUD ALERT {} raised for transaction {} on account {}, risk {}, rules {}",
                alert.getAlertId(), transaction.getTransactionId(), transaction.getAccount().getAccountNumber(),
                assessment.riskLevel(), assessment.breaches().stream().map(RuleBreach::ruleCode).toList());
        return alert;
    }

    /**
     * The alert queue (US-12), oldest first, at most {@value FraudAlertRepository#QUEUE_LIMIT}.
     *
     * @param status the status to list, OPEN for the work queue
     * @return the alerts
     */
    @Transactional(readOnly = true)
    public List<AlertResponse> listByStatus(AlertStatus status) {
        return alerts.findTop100ByAlertStatusOrderByRaisedAtAscAlertIdAsc(status).stream()
                .map(AlertResponse::from)
                .toList();
    }

    /**
     * Assigns an alert to a fraud analyst and moves it to INVESTIGATING (US-13). An alert that is
     * already INVESTIGATING can be given to another analyst.
     *
     * @param alertId  the alert id
     * @param username the analyst's username
     * @return the updated alert
     * @throws NotFoundException     ALERT_NOT_FOUND or USER_NOT_FOUND
     * @throws BusinessRuleException USER_NOT_ANALYST or ALERT_ALREADY_CLOSED
     */
    @Transactional
    public AlertResponse assign(long alertId, String username) {
        FraudAlert alert = load(alertId);
        AppUser user = users.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(ErrorCode.USER_NOT_FOUND,
                        "User " + username + " does not exist"));
        if (!user.isFraudAnalyst()) {
            throw new BusinessRuleException(ErrorCode.USER_NOT_ANALYST,
                    "User " + username + " is not a fraud analyst");
        }
        requireNotClosed(alert);
        Map<String, Object> before = statusValues(alert);
        alert.assignTo(user);
        auditService.record(AuditService.FRAUD_ALERT, alert.getAlertId().toString(), AuditAction.UPDATE,
                user.getUserId(), before, statusValues(alert));
        log.info("Alert {} assigned to {}", alertId, username);
        return AlertResponse.from(alert);
    }

    /**
     * Closes an alert with an outcome and sets resolved_at (US-14). There is no login (Q-09), so the
     * audit row names the assigned analyst as the user, or no user for an alert closed while OPEN.
     *
     * @param alertId the alert id
     * @param outcome CLOSED_FRAUD or CLOSED_FALSE_POSITIVE, already checked by Bean Validation
     * @return the updated alert
     * @throws NotFoundException     ALERT_NOT_FOUND
     * @throws BusinessRuleException ALERT_ALREADY_CLOSED
     */
    @Transactional
    public AlertResponse close(long alertId, String outcome) {
        FraudAlert alert = load(alertId);
        requireNotClosed(alert);
        Map<String, Object> before = statusValues(alert);
        alert.close(AlertStatus.valueOf(outcome), now());
        Long closedBy = alert.getAssignedTo() == null ? null : alert.getAssignedTo().getUserId();
        auditService.record(AuditService.FRAUD_ALERT, alert.getAlertId().toString(), AuditAction.UPDATE, closedBy,
                before, statusValues(alert));
        log.info("Alert {} closed as {}", alertId, outcome);
        return AlertResponse.from(alert);
    }

    /**
     * Finds the alert of one transaction (US-04).
     *
     * @param transactionId the SB reference
     * @return the alert, or empty for a transaction that was not flagged
     */
    @Transactional(readOnly = true)
    public Optional<FraudAlert> findForTransaction(String transactionId) {
        return alerts.findByTransactionTransactionId(transactionId);
    }

    /**
     * Finds the alerts of many transactions in one query, for the account listing (US-05).
     *
     * @param transactions the transactions on one page
     * @return alerts keyed by SB reference, transactions without an alert are not in the map
     */
    @Transactional(readOnly = true)
    public Map<String, FraudAlert> findForTransactions(Collection<BankTransaction> transactions) {
        if (transactions.isEmpty()) {
            return Map.of();
        }
        return alerts.findByTransactionIn(transactions).stream()
                .collect(Collectors.toMap(alert -> alert.getTransaction().getTransactionId(), Function.identity()));
    }

    /** The columns a status change can touch, used for audit_log old_value and new_value. */
    private static Map<String, Object> statusValues(FraudAlert alert) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("alertStatus", alert.getAlertStatus().name());
        values.put("assignedTo", alert.getAssignedTo() == null ? null : alert.getAssignedTo().getUsername());
        values.put("resolvedAt", alert.getResolvedAt());
        return values;
    }

    /** PostgreSQL TIMESTAMP keeps microseconds, so the response shows what a later read returns. */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }

    private FraudAlert load(long alertId) {
        alerts.lockByAlertId(alertId).orElseThrow(() -> alertNotFound(alertId));
        return alerts.findWithDetailsByAlertId(alertId).orElseThrow(() -> alertNotFound(alertId));
    }

    private static NotFoundException alertNotFound(long alertId) {
        return new NotFoundException(ErrorCode.ALERT_NOT_FOUND, "Alert " + alertId + " does not exist");
    }

    private void requireNotClosed(FraudAlert alert) {
        if (alert.getAlertStatus().isClosed()) {
            throw new BusinessRuleException(ErrorCode.ALERT_ALREADY_CLOSED,
                    "Alert " + alert.getAlertId() + " is already " + alert.getAlertStatus());
        }
    }
}
