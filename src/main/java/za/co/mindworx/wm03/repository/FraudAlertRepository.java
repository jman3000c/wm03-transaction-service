package za.co.mindworx.wm03.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.AlertStatus;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;

/**
 * Reads, inserts and updates {@code fraud_alert} rows. The broken rules of many alerts are loaded
 * in batches ({@code hibernate.default_batch_fetch_size}) rather than one query per alert.
 *
 * @author MANDLA_JIANE
 */
public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {

    /** The most alerts the queue returns in one call. */
    int QUEUE_LIMIT = 100;

    /**
     * The alert queue (US-12): alerts in one status, oldest first, at most {@value #QUEUE_LIMIT}.
     *
     * @param status the status to list
     * @return the alerts with their transaction, risk level and analyst loaded
     */
    @EntityGraph(attributePaths = {"transaction", "transaction.account", "transaction.riskLevel", "assignedTo"})
    List<FraudAlert> findTop100ByAlertStatusOrderByRaisedAtAscAlertIdAsc(AlertStatus status);

    /**
     * Loads one alert for an update or a response.
     *
     * @param alertId the alert id
     * @return the alert, or empty when the id is unknown
     */
    @EntityGraph(attributePaths = {"transaction", "transaction.account", "transaction.riskLevel", "assignedTo"})
    Optional<FraudAlert> findWithDetailsByAlertId(Long alertId);

    /**
     * Finds the alert of a transaction, if it has one (US-04).
     *
     * @param transactionId the SB reference
     * @return the alert, or empty for a transaction that was not flagged
     */
    @EntityGraph(attributePaths = {"assignedTo"})
    Optional<FraudAlert> findByTransactionTransactionId(String transactionId);

    /**
     * Finds the alerts of several transactions in one query (US-05 listing).
     *
     * @param transactions the transactions
     * @return their alerts, transactions without one are left out
     */
    @EntityGraph(attributePaths = {"transaction", "assignedTo"})
    List<FraudAlert> findByTransactionIn(Collection<BankTransaction> transactions);
}
