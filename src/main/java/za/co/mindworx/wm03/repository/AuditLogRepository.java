package za.co.mindworx.wm03.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import za.co.mindworx.wm03.domain.AuditLog;

/**
 * Inserts {@code audit_log} rows (US-15).
 *
 * @author MANDLA_JIANE
 */
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
}
