package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import za.co.mindworx.wm03.domain.BankTransaction;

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
        String riskLevel) {

    /**
     * Copies a transaction into a response. Must be called inside a database transaction because
     * the reference rows are loaded lazily.
     *
     * @param tx the transaction
     * @return the response body
     */
    public static TransactionResponse from(BankTransaction tx) {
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
                tx.getRiskLevel().getLevelName());
    }
}
