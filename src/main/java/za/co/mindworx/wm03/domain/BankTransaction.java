package za.co.mindworx.wm03.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.springframework.data.domain.Persistable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/**
 * One financial transaction posted against an account ({@code bank_transaction} table).
 *
 * <p>The primary key is the bank reference, for example SB200000. The server assigns it from the
 * {@code bank_transaction_ref_seq} sequence (WA0101 Q-01), so the entity implements
 * {@link Persistable}. Without it Spring Data would see a non-null id, assume the row already
 * exists and run an extra SELECT before every insert.</p>
 *
 * @author MANDLA_JIANE
 */
@Entity
@Table(name = "bank_transaction")
public class BankTransaction implements Persistable<String> {

    @Id
    @Column(name = "transaction_id", length = 10)
    private String transactionId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "account_id", nullable = false)
    private Account account;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "transaction_type_id", nullable = false)
    private TransactionType transactionType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "channel_id", nullable = false)
    private Channel channel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "location_id", nullable = false)
    private Location location;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "status_id", nullable = false)
    private TransactionStatus status;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "risk_level_id", nullable = false)
    private RiskLevel riskLevel;

    @Column(name = "transaction_date", nullable = false)
    private LocalDateTime transactionDate;

    @Column(name = "amount_zar", nullable = false, precision = 15, scale = 2)
    private BigDecimal amountZar;

    @Transient
    private boolean newEntity = true;

    /** Required by JPA. */
    protected BankTransaction() {
    }

    /**
     * Creates a new transaction that has not been saved yet. Status and risk level are set with
     * {@link #recordOutcome(TransactionStatus, RiskLevel)} once the fraud rules have run.
     *
     * @param transactionId   the new SB reference
     * @param account         the account the transaction is posted against
     * @param transactionType the type, for example EFT Payment
     * @param channel         the channel it came through
     * @param location        the city it was made in
     * @param transactionDate when the customer made it, server local time
     * @param amountZar       the amount in rand, greater than zero
     */
    public BankTransaction(String transactionId, Account account, TransactionType transactionType, Channel channel,
            Location location, LocalDateTime transactionDate, BigDecimal amountZar) {
        this.transactionId = transactionId;
        this.account = account;
        this.transactionType = transactionType;
        this.channel = channel;
        this.location = location;
        this.transactionDate = transactionDate;
        this.amountZar = amountZar;
    }

    /**
     * Stores the result of the fraud check on the transaction.
     *
     * @param status    Success or Flagged
     * @param riskLevel Low, Medium or High
     */
    public void recordOutcome(TransactionStatus status, RiskLevel riskLevel) {
        this.status = status;
        this.riskLevel = riskLevel;
    }

    @PostLoad
    @PostPersist
    void markNotNew() {
        this.newEntity = false;
    }

    /**
     * Returns the SB reference.
     *
     * @return the SB reference
     */
    @Override
    public String getId() {
        return transactionId;
    }

    /**
     * Returns true until the row has been inserted or loaded.
     *
     * @return true until the row has been inserted or loaded
     */
    @Override
    public boolean isNew() {
        return newEntity;
    }

    /**
     * Returns the SB reference.
     *
     * @return the SB reference
     */
    public String getTransactionId() {
        return transactionId;
    }

    /**
     * Returns the account the transaction is posted against.
     *
     * @return the account the transaction is posted against
     */
    public Account getAccount() {
        return account;
    }

    /**
     * Returns the transaction type.
     *
     * @return the transaction type
     */
    public TransactionType getTransactionType() {
        return transactionType;
    }

    /**
     * Returns the channel.
     *
     * @return the channel
     */
    public Channel getChannel() {
        return channel;
    }

    /**
     * Returns the city.
     *
     * @return the city
     */
    public Location getLocation() {
        return location;
    }

    /**
     * Returns Success or Flagged for transactions made through the API.
     *
     * @return Success or Flagged for transactions made through the API
     */
    public TransactionStatus getStatus() {
        return status;
    }

    /**
     * Returns Low, Medium or High.
     *
     * @return Low, Medium or High
     */
    public RiskLevel getRiskLevel() {
        return riskLevel;
    }

    /**
     * Returns when the customer made the transaction.
     *
     * @return when the customer made the transaction
     */
    public LocalDateTime getTransactionDate() {
        return transactionDate;
    }

    /**
     * Returns the amount in rand.
     *
     * @return the amount in rand
     */
    public BigDecimal getAmountZar() {
        return amountZar;
    }
}
