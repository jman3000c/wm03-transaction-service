package za.co.mindworx.wm03.service;

import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.domain.Account;
import za.co.mindworx.wm03.domain.Channel;
import za.co.mindworx.wm03.domain.Location;
import za.co.mindworx.wm03.domain.TransactionType;
import za.co.mindworx.wm03.repository.AccountRepository;
import za.co.mindworx.wm03.repository.ChannelRepository;
import za.co.mindworx.wm03.repository.LocationRepository;
import za.co.mindworx.wm03.repository.TransactionTypeRepository;
import za.co.mindworx.wm03.web.dto.TransactionRequest;

/**
 * Business checks on a new transaction, kept out of {@link TransactionService} so they can be unit
 * tested on their own (mentor feedback M-03).
 *
 * <p>Field format checks (missing values, amount of zero) are done earlier by Bean Validation on
 * {@link TransactionRequest} and return 400. The checks here need the database and return 422.</p>
 *
 * @author MANDLA_JIANE
 */
@Component
public class TransactionValidator {

    private final AccountRepository accounts;
    private final TransactionTypeRepository types;
    private final ChannelRepository channels;
    private final LocationRepository locations;

    /**
     * @param accounts  account lookups
     * @param types     transaction type lookups
     * @param channels  channel lookups
     * @param locations city lookups
     */
    public TransactionValidator(AccountRepository accounts, TransactionTypeRepository types,
            ChannelRepository channels, LocationRepository locations) {
        this.accounts = accounts;
        this.types = types;
        this.channels = channels;
        this.locations = locations;
    }

    /**
     * Checks a request against the database.
     *
     * @param request a request that already passed Bean Validation
     * @return the rows found, ready to build the transaction from
     * @throws BusinessRuleException with the first rule that fails
     */
    public ValidatedTransaction validate(TransactionRequest request) {
        Account account = accounts.findByAccountNumber(request.accountNumber())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_ACCOUNT,
                        "Account " + request.accountNumber() + " does not exist"));
        TransactionType type = types.findByTypeNameIgnoreCase(request.transactionType())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_TRANSACTION_TYPE,
                        "Transaction type '" + request.transactionType() + "' is not known"));
        Channel channel = channels.findByChannelNameIgnoreCase(request.channel())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_CHANNEL,
                        "Channel '" + request.channel() + "' is not known"));
        Location location = locations.findByCityIgnoreCase(request.city())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_CITY,
                        "City '" + request.city() + "' is not known"));
        return new ValidatedTransaction(account, type, channel, location);
    }
}
