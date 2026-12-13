package za.co.mindworx.wm03.domain;

import java.time.LocalDate;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A bank account held by one customer ({@code account} table).
 *
 * <p>The service never changes accounts, it only reads them to check that a new transaction is
 * posted against a known, active account (WA0101 Q-06). The customer is kept as a plain id because
 * no user story reads customer details.</p>
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "account")
public class Account {

    @Id
    @Column(name = "account_id")
    private Long accountId;

    @Column(name = "account_number", nullable = false, length = 10)
    private String accountNumber;

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "account_type", nullable = false, length = 20)
    private String accountType;

    @Column(name = "opened_date")
    private LocalDate openedDate;

    @Column(name = "is_active", nullable = false)
    private boolean active;

    /** Required by JPA. */
    protected Account() {
    }

    /** @return the surrogate key */
    public Long getAccountId() {
        return accountId;
    }

    /** @return the 10 digit account number used by channel systems */
    public String getAccountNumber() {
        return accountNumber;
    }

    /** @return the id of the owning customer */
    public Long getCustomerId() {
        return customerId;
    }

    /** @return CHEQUE, SAVINGS or CREDIT */
    public String getAccountType() {
        return accountType;
    }

    /** @return the date the account was opened, may be null for loaded history */
    public LocalDate getOpenedDate() {
        return openedDate;
    }

    /** @return true when new transactions may be posted against the account */
    public boolean isActive() {
        return active;
    }
}
