package za.co.mindworx.wm03.service;

import za.co.mindworx.wm03.domain.Account;
import za.co.mindworx.wm03.domain.Channel;
import za.co.mindworx.wm03.domain.Location;
import za.co.mindworx.wm03.domain.TransactionType;

/**
 * The rows that {@link TransactionValidator} looked up while checking a request. Handing them on
 * means {@link TransactionService} does not read the same rows a second time.
 *
 * @param account         the active account
 * @param transactionType the transaction type
 * @param channel         the channel
 * @param location        the city
 * @author MANDLA_JIANE
 */
public record ValidatedTransaction(Account account, TransactionType transactionType, Channel channel,
        Location location) {
}
