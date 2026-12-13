package za.co.mindworx.wm03.web.dto;

import java.util.List;

import za.co.mindworx.wm03.domain.FraudAlert;

/**
 * The alert part of a transaction response (US-04, US-11).
 *
 * @param alertId     the alert id
 * @param alertStatus OPEN, INVESTIGATING, CLOSED_FRAUD or CLOSED_FALSE_POSITIVE
 * @param assignedTo  the analyst's username, null while OPEN
 * @param rules       the broken rules in rule id order
 * @author MANDLA_JIANE
 */
public record AlertSummary(Long alertId, String alertStatus, String assignedTo, List<RuleResult> rules) {

    /**
     * Copies the given row into a response record.
     *
     * @param alert the alert, inside a database transaction
     * @return the summary
     */
    public static AlertSummary from(FraudAlert alert) {
        return new AlertSummary(alert.getAlertId(), alert.getAlertStatus().name(),
                alert.getAssignedTo() == null ? null : alert.getAssignedTo().getUsername(),
                alert.getBrokenRules().stream().map(RuleResult::from).toList());
    }
}
