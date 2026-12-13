package za.co.mindworx.wm03.domain;

/**
 * The values allowed by the {@code ck_audit_log_action} check constraint on {@code audit_log}.
 *
 * @author MANDLA_JIANE
 */
public enum AuditAction {

    /** A row was added. */
    INSERT,

    /** A row was changed. */
    UPDATE,

    /** A row was removed. Not used by the WM03 API, nothing is deleted. */
    DELETE
}
