package za.co.mindworx.wm03.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import za.co.mindworx.wm03.domain.Account;
import za.co.mindworx.wm03.domain.BankTransaction;

/**
 * Reads and inserts {@code bank_transaction} rows.
 *
 * @author MANDLA_JIANE
 */
public interface BankTransactionRepository extends JpaRepository<BankTransaction, String> {

    /**
     * Takes the next number from {@code bank_transaction_ref_seq} (WA0101 Q-01). The caller adds
     * the SB prefix. A number taken by a request that later rolls back is not reused, so gaps in
     * the references are expected.
     *
     * @return the next reference number, 200000 or higher
     */
    @Query(value = "SELECT nextval('bank_transaction_ref_seq')", nativeQuery = true)
    long nextReferenceNumber();

    /**
     * Takes a PostgreSQL transaction-level advisory lock on one account (BUG-01). A second
     * transaction for the same account waits here until the first commits or rolls back, so the
     * velocity and location rules always see the transactions stored before them. Transactions on
     * other accounts are not blocked.
     *
     * @param accountId the account id, used as the lock key
     * @return always 1
     */
    @Query(value = "SELECT count(*) FROM (SELECT pg_advisory_xact_lock(:accountId)) AS account_lock", nativeQuery = true)
    long lockAccount(@Param("accountId") long accountId);

    /**
     * Loads one transaction with all its reference rows (US-04).
     *
     * @param transactionId the SB reference
     * @return the transaction, or empty when the reference is unknown
     */
    @EntityGraph(attributePaths = {"account", "transactionType", "channel", "location", "status", "riskLevel"})
    Optional<BankTransaction> findWithDetailsByTransactionId(String transactionId);

    /**
     * Lists the transactions of one account, newest first (US-05). The reference breaks ties
     * between transactions made at the same time, so paging is stable.
     *
     * @param account  the account
     * @param pageable page number and size, any sort in it is ignored by the method name
     * @return one page of transactions
     */
    @EntityGraph(attributePaths = {"account", "transactionType", "channel", "location", "status", "riskLevel"})
    Page<BankTransaction> findByAccountOrderByTransactionDateDescTransactionIdDesc(Account account, Pageable pageable);

    /**
     * Counts the transactions of an account made inside a time window, both ends included.
     * Used by the VEL_LIMIT rule (US-06).
     *
     * @param account the account
     * @param from    start of the window
     * @param to      end of the window
     * @return the number of stored transactions in the window
     */
    long countByAccountAndTransactionDateBetween(Account account, LocalDateTime from, LocalDateTime to);

    /**
     * Finds the latest transaction of an account inside a time window, both ends included, with its
     * location loaded. Used by the LOC_MISMATCH rule (US-07).
     *
     * @param account the account
     * @param from    start of the window
     * @param to      end of the window
     * @return the latest transaction in the window, or empty when there is none
     */
    @EntityGraph(attributePaths = {"location"})
    Optional<BankTransaction> findFirstByAccountAndTransactionDateBetweenOrderByTransactionDateDescTransactionIdDesc(
            Account account, LocalDateTime from, LocalDateTime to);
}
