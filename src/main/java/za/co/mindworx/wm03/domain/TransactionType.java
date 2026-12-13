package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reference row from {@code transaction_type}, for example ATM Withdrawal (DR) or Salary Deposit (CR).
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "transaction_type")
public class TransactionType {

    /** Name of the type that the INTL_HIGH_RISK rule applies to (US-09). */
    public static final String INTERNATIONAL_PAYMENT = "International Payment";

    @Id
    @Column(name = "transaction_type_id")
    private Short transactionTypeId;

    @Column(name = "type_name", nullable = false, length = 30)
    private String typeName;

    /** CHAR(2) column, so Hibernate must treat it as fixed length when it validates the schema. */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "direction", nullable = false, length = 2)
    private String direction;

    /** Required by JPA. */
    protected TransactionType() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Short getTransactionTypeId() {
        return transactionTypeId;
    }

    /**
     * Returns the display name, unique.
     *
     * @return the display name, unique
     */
    public String getTypeName() {
        return typeName;
    }

    /**
     * Returns DR for money out of the account, CR for money in.
     *
     * @return DR for money out of the account, CR for money in
     */
    public String getDirection() {
        return direction;
    }
}
