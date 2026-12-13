package za.co.mindworx.wm03.domain;

import java.time.LocalDateTime;

import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * One append-only change record ({@code audit_log} table, US-15). Rows are only ever inserted,
 * the {@code wm03_app} role has no UPDATE or DELETE on the table.
 *
 * @author MANDLA_JIANE
 */
@Entity
@Immutable
@Table(name = "audit_log")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "entity_name", nullable = false, length = 40)
    private String entityName;

    @Column(name = "entity_key", nullable = false, length = 40)
    private String entityKey;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, length = 10)
    private AuditAction action;

    /** JSONB column, the text is written as it is. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "old_value")
    private String oldValue;

    /** JSONB column, the text is written as it is. */
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "new_value")
    private String newValue;

    @Column(name = "logged_at", nullable = false)
    private LocalDateTime loggedAt;

    /** Required by JPA. */
    protected AuditLog() {
    }

    /**
     * @param userId     the staff user who made the change, null for system actions
     * @param entityName the table that changed, for example bank_transaction
     * @param entityKey  the key of the changed row
     * @param action     INSERT or UPDATE
     * @param oldValue   the values before the change as JSON, null for an insert
     * @param newValue   the values after the change as JSON
     * @param loggedAt   when the change was made
     */
    public AuditLog(Long userId, String entityName, String entityKey, AuditAction action, String oldValue,
            String newValue, LocalDateTime loggedAt) {
        this.userId = userId;
        this.entityName = entityName;
        this.entityKey = entityKey;
        this.action = action;
        this.oldValue = oldValue;
        this.newValue = newValue;
        this.loggedAt = loggedAt;
    }

    /** @return the surrogate key */
    public Long getAuditId() {
        return auditId;
    }

    /** @return the staff user, null for system actions */
    public Long getUserId() {
        return userId;
    }

    /** @return the table that changed */
    public String getEntityName() {
        return entityName;
    }

    /** @return the key of the changed row */
    public String getEntityKey() {
        return entityKey;
    }

    /** @return INSERT or UPDATE */
    public AuditAction getAction() {
        return action;
    }

    /** @return the old values as JSON, null for an insert */
    public String getOldValue() {
        return oldValue;
    }

    /** @return the new values as JSON */
    public String getNewValue() {
        return newValue;
    }

    /** @return when the change was made */
    public LocalDateTime getLoggedAt() {
        return loggedAt;
    }
}
