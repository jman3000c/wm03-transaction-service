package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/v1/transactions}. The client never sends the SB reference, the server
 * assigns it (WA0101 Q-01).
 *
 * <p>The annotations are the field checks of US-02. A failure returns 400 with every failed field
 * listed. Checks that need the database are done afterwards by {@code TransactionValidator}.</p>
 *
 * <p>Spaces around the text values are removed before any check (BUG-04), so {@code "Durban "}
 * is Durban and a value of only spaces is still blank.</p>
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
        @NotBlank @Pattern(regexp = "\\d{10}", message = "must be exactly 10 digits") String accountNumber,
        @NotBlank @Size(max = 30) String transactionType,
        @NotBlank @Size(max = 30) String channel,
        @NotBlank @Size(max = 50) String city,
        @NotNull LocalDateTime transactionDate,
        @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal amountZar) {

    /**
     * Removes spaces around the text values (BUG-04).
     */
    public TransactionRequest {
        accountNumber = strip(accountNumber);
        transactionType = strip(transactionType);
        channel = strip(channel);
        city = strip(city);
    }

    private static String strip(String value) {
        return value == null ? null : value.strip();
    }
}
