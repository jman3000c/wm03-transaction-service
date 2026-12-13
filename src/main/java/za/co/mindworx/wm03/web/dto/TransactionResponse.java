package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;

/**
 * A transaction as returned by the API.
 *
 * @param reference       the SB reference
 * @param accountNumber   the account number
 * @param transactionType the type name
 * @param direction       DR or CR
 * @param channel         the channel name
 * @param city            the city
 * @param transactionDate when the customer made it
 * @param amountZar       the amount in rand
 * @param status          Success or Flagged for new transactions, loaded history may also show Pending or Failed
 * @param riskLevel       Low, Medium or High
 * @param alert           the fraud alert with the broken rules, null when the transaction was not flagged
 * @author MANDLA_JIANE
 */
public record TransactionResponse(
        String reference,
        String accountNumber,
        String transactionType,
        String direction,
        String channel,
        String city,
        LocalDateTime transactionDate,
        BigDecimal amountZar,
        String status,
        String riskLevel,
        AlertSummary alert) {

    /**
     * Copies a transaction into a response. Must be called inside a database transaction because
     * the reference rows are loaded lazily.
     *
     * @param tx    the transaction
     * @param alert its alert, or null when it has none
     * @return the response body
     */
    public static TransactionResponse from(BankTransaction tx, FraudAlert alert) {
        return new TransactionResponse(
                tx.getTransactionId(),
                tx.getAccount().getAccountNumber(),
                tx.getTransactionType().getTypeName(),
                tx.getTransactionType().getDirection(),
                tx.getChannel().getChannelName(),
                tx.getLocation().getCity(),
                tx.getTransactionDate(),
                tx.getAmountZar(),
                tx.getStatus().getStatusName(),
                tx.getRiskLevel().getLevelName(),
                alert == null ? null : AlertSummary.from(alert));
    }
}
