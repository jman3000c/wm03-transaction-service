package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reference row from {@code transaction_status}. The API only writes Success and Flagged (WA0101 Q-05).
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "transaction_status")
public class TransactionStatus {

    /** Status of a transaction that broke no fraud rule. */
    public static final String SUCCESS = "Success";

    /** Status of a transaction that broke at least one fraud rule. The channel must not settle it. */
    public static final String FLAGGED = "Flagged";

    @Id
    @Column(name = "status_id")
    private Short statusId;

    @Column(name = "status_name", nullable = false, length = 20)
    private String statusName;

    @Column(name = "is_final", nullable = false)
    private boolean finalStatus;

    /** Required by JPA. */
    protected TransactionStatus() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Short getStatusId() {
        return statusId;
    }

    /**
     * Returns the display name, unique.
     *
     * @return the display name, unique
     */
    public String getStatusName() {
        return statusName;
    }

    /**
     * Returns true when no further processing is expected.
     *
     * @return true when no further processing is expected
     */
    public boolean isFinalStatus() {
        return finalStatus;
    }
}
