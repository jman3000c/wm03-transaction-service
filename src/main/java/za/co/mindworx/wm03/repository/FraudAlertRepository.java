package za.co.mindworx.wm03.repository;


import java.util.Collection;
import java.util.List;
import java.util.Optional;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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
     * Loads one alert with its transaction, account, risk level and analyst for a response.
     *
     * @param alertId the alert id
     * @return the alert, or empty when the id is unknown
     */
    @EntityGraph(attributePaths = {"transaction", "transaction.account", "transaction.riskLevel", "assignedTo"})
    Optional<FraudAlert> findWithDetailsByAlertId(Long alertId);

    /**
     * Locks one fraud_alert row until commit with SELECT ... FOR NO KEY UPDATE (BUG-03). A second
     * assign or close of the same alert waits here, then reads the first one's result, so a closed
     * alert can only be closed once. Only the alert row is read and locked. The joined lookup
     * entities are read-only, and Hibernate refuses to lock them when they are already loaded.
     * wm03_app has UPDATE on fraud_alert columns, which the row lock needs.
     *
     * @param alertId the alert id
     * @return the alert, or empty when the id is unknown
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM FraudAlert a WHERE a.alertId = :alertId")
    Optional<FraudAlert> lockByAlertId(@Param("alertId") Long alertId);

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
