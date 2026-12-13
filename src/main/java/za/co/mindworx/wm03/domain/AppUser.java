package za.co.mindworx.wm03.domain;

import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A staff user of the monitoring system ({@code app_user} table). There is no login in WM03
 * (WA0101 Q-09), the username in the assign request is checked against this table.
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "app_user")
public class AppUser {

    /** The only role allowed to work fraud alerts. */
    public static final String ROLE_FRAUD_ANALYST = "FRAUD_ANALYST";

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Column(name = "username", nullable = false, length = 40)
    private String username;

    @Column(name = "full_name", nullable = false, length = 100)
    private String fullName;

    @Column(name = "role", nullable = false, length = 20)
    private String role;

    /** Required by JPA. */
    protected AppUser() {
    }

    /**
     * Returns the surrogate key.
     *
     * @return the surrogate key
     */
    public Long getUserId() {
        return userId;
    }

    /**
     * Returns the unique login name.
     *
     * @return the unique login name
     */
    public String getUsername() {
        return username;
    }

    /**
     * Returns the person's full name.
     *
     * @return the person's full name
     */
    public String getFullName() {
        return fullName;
    }

    /**
     * Returns FRAUD_ANALYST, OPS or ADMIN.
     *
     * @return FRAUD_ANALYST, OPS or ADMIN
     */
    public String getRole() {
        return role;
    }

    /**
     * Returns true when the user may be assigned fraud alerts.
     *
     * @return true when the user may be assigned fraud alerts
     */
    public boolean isFraudAnalyst() {
        return ROLE_FRAUD_ANALYST.equals(role);
    }
}
