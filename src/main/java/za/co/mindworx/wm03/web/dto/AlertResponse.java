package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;

/**
 * An alert in the queue or after an assign or close (US-12 to US-14).
 *
 * @param alertId              the alert id
 * @param transactionReference the SB reference of the flagged transaction
 * @param accountNumber        the account the transaction was posted against
 * @param amountZar            the transaction amount
 * @param riskLevel            Medium or High
 * @param alertStatus          OPEN, INVESTIGATING, CLOSED_FRAUD or CLOSED_FALSE_POSITIVE
 * @param assignedTo           the analyst's username, null while OPEN
 * @param raisedAt             when the alert was raised
 * @param resolvedAt           when it was closed, null while open
 * @param rules                the broken rules in rule id order
 * @author MANDLA_JIANE
 */
public record AlertResponse(
        Long alertId,
        String transactionReference,
        String accountNumber,
        BigDecimal amountZar,
        String riskLevel,
        String alertStatus,
        String assignedTo,
        LocalDateTime raisedAt,
        LocalDateTime resolvedAt,
        List<RuleResult> rules) {

    /**
     * Copies the given row into a response record.
     *
     * @param alert the alert, inside a database transaction
     * @return the response body
     */
    public static AlertResponse from(FraudAlert alert) {
        BankTransaction tx = alert.getTransaction();
        return new AlertResponse(
                alert.getAlertId(),
                tx.getTransactionId(),
                tx.getAccount().getAccountNumber(),
                tx.getAmountZar(),
                tx.getRiskLevel().getLevelName(),
                alert.getAlertStatus().name(),
                alert.getAssignedTo() == null ? null : alert.getAssignedTo().getUsername(),
                alert.getRaisedAt(),
                alert.getResolvedAt(),
                alert.getBrokenRules().stream().map(RuleResult::from).toList());
    }
}
