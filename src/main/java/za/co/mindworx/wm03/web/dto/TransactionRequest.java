package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Body of {@code POST /api/v1/transactions}. The client never sends the SB reference, the server
 * assigns it (WA0101 Q-01).
 *
 * @param accountNumber   the 10 digit account number
 * @param transactionType a type name, for example EFT Payment
 * @param channel         a channel name, for example Mobile App
 * @param city            the city the transaction was made in
 * @param transactionDate when the customer made it, ISO format without a zone, server local time
 * @param amountZar       the amount in rand with at most 2 decimals
 * @author MANDLA_JIANE
 */
public record TransactionRequest(
        String accountNumber,
        String transactionType,
        String channel,
        String city,
        LocalDateTime transactionDate,
        BigDecimal amountZar) {
}
