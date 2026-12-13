package za.co.mindworx.wm03.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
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
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;
import za.co.mindworx.wm03.fraud.FraudAssessment;
import za.co.mindworx.wm03.fraud.RuleBreach;
import za.co.mindworx.wm03.repository.FraudAlertRepository;
import za.co.mindworx.wm03.repository.FraudRuleRepository;
import za.co.mindworx.wm03.web.dto.AlertResponse;

/**
 * Raises and lists fraud alerts (EP-03).
 *
 * @author MANDLA_JIANE
 */
@Service
public class AlertService {

    private static final Logger log = LoggerFactory.getLogger(AlertService.class);

    private final FraudAlertRepository alerts;
    private final FraudRuleRepository rules;
    private final Clock clock;

    /**
     * @param alerts alert reads and writes
     * @param rules  gives rule references for the broken rule rows
     * @param clock  source of raised_at and resolved_at
     */
    public AlertService(FraudAlertRepository alerts, FraudRuleRepository rules, Clock clock) {
        this.alerts = alerts;
        this.rules = rules;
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

    /** PostgreSQL TIMESTAMP keeps microseconds, so the response shows what a later read returns. */
    private LocalDateTime now() {
        return LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS);
    }
}
