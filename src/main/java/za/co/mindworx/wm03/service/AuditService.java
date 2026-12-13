package za.co.mindworx.wm03.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.AuditLog;
import za.co.mindworx.wm03.repository.AuditLogRepository;

/**
 * Writes the audit trail (US-15, WA0101 Q-08, mentor feedback M-04). Called by
 * {@link TransactionService} and {@link AlertService}, never by a database trigger, so the logic
 * stays visible and testable.
 *
 * @author MANDLA_JIANE
 */
@Service
public class AuditService {

    /** Table name used for transaction rows. */
    public static final String BANK_TRANSACTION = "bank_transaction";

    /** Table name used for alert rows. */
    public static final String FRAUD_ALERT = "fraud_alert";

    private final AuditLogRepository logs;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    /**
     * Creates the audit service.
     *
     * @param logs       inserts the rows
     * @param jsonMapper the application's Jackson mapper, so audit JSON matches the API JSON
     * @param clock      source of logged_at
     */
    public AuditService(AuditLogRepository logs, JsonMapper jsonMapper, Clock clock) {
        this.logs = logs;
        this.jsonMapper = jsonMapper;
        this.clock = clock;
    }

    /**
     * Records one change. {@link Propagation#MANDATORY} makes the call fail if there is no
     * database transaction, so an audit row can never be committed without the change it
     * describes, or the change without its audit row.
     *
     * @param entityName the table that changed, see the constants
     * @param entityKey  the key of the changed row
     * @param action     INSERT or UPDATE
     * @param userId     the staff user who made the change, null for system actions
     * @param oldValue   the values before the change, null for an insert, written as JSON
     * @param newValue   the values after the change, written as JSON
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String entityName, String entityKey, AuditAction action, Long userId, Object oldValue,
            Object newValue) {
        logs.save(new AuditLog(userId, entityName, entityKey, action, toJson(oldValue), toJson(newValue),
                LocalDateTime.now(clock).truncatedTo(ChronoUnit.MICROS)));
    }

    private String toJson(Object value) {
        return value == null ? null : jsonMapper.writeValueAsString(value);
    }
}
