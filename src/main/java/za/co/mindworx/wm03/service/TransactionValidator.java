package za.co.mindworx.wm03.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.config.FraudProperties;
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

    /**
     * Channels each transaction type may come through, agreed with the mentor on 05 August 2026
     * (WA0101 Q-07, allow-list in WA0101.03). Applies to new transactions only, loaded WM02
     * history is left as it is.
     */
    static final Map<String, Set<String>> ALLOWED_CHANNELS = Map.of(
            "ATM Withdrawal", Set.of("ATM"),
            "Cash Deposit", Set.of("ATM", "Branch"),
            "Debit Order", Set.of("Online Banking"),
            "EFT Payment", Set.of("Branch", "Mobile App", "Online Banking"),
            "International Payment", Set.of("Branch", "Mobile App", "Online Banking"),
            "Online Transfer", Set.of("Mobile App", "Online Banking"),
            "POS Purchase", Set.of("POS Terminal"),
            "Salary Deposit", Set.of("Online Banking"));

    private final AccountRepository accounts;
    private final TransactionTypeRepository types;
    private final ChannelRepository channels;
    private final LocationRepository locations;
    private final Clock clock;
    private final FraudProperties properties;

    /**
     * Creates the transaction validator.
     *
     * @param accounts   account lookups
     * @param types      transaction type lookups
     * @param channels   channel lookups
     * @param locations  city lookups
     * @param clock      source of the server time for the future date check
     * @param properties holds the future date tolerance
     */
    public TransactionValidator(AccountRepository accounts, TransactionTypeRepository types,
            ChannelRepository channels, LocationRepository locations, Clock clock, FraudProperties properties) {
        this.accounts = accounts;
        this.types = types;
        this.channels = channels;
        this.locations = locations;
        this.clock = clock;
        this.properties = properties;
    }

    /**
     * Checks a request against the database.
     *
     * @param request a request that already passed Bean Validation
     * @return the rows found, ready to build the transaction from
     * @throws BusinessRuleException with the first rule that fails, checked in this order: account
     *                               known and active, type, channel and city known, type and
     *                               channel pair allowed, date not in the future
     */
    public ValidatedTransaction validate(TransactionRequest request) {
        Account account = accounts.findByAccountNumber(request.accountNumber())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_ACCOUNT,
                        "Account " + request.accountNumber() + " does not exist"));
        checkAccountActive(account);
        TransactionType type = types.findByTypeNameIgnoreCase(request.transactionType())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_TRANSACTION_TYPE,
                        "Transaction type '" + request.transactionType() + "' is not known"));
        Channel channel = channels.findByChannelNameIgnoreCase(request.channel())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_CHANNEL,
                        "Channel '" + request.channel() + "' is not known"));
        Location location = locations.findByCityIgnoreCase(request.city())
                .orElseThrow(() -> new BusinessRuleException(ErrorCode.UNKNOWN_CITY,
                        "City '" + request.city() + "' is not known"));
        checkTypeChannelPair(type, channel);
        checkNotFuture(request.transactionDate());
        return new ValidatedTransaction(account, type, channel, location);
    }

    private void checkAccountActive(Account account) {
        if (!account.isActive()) {
            throw new BusinessRuleException(ErrorCode.ACCOUNT_INACTIVE,
                    "Account " + account.getAccountNumber() + " is not active");
        }
    }

    private void checkTypeChannelPair(TransactionType type, Channel channel) {
        Set<String> allowed = ALLOWED_CHANNELS.getOrDefault(type.getTypeName(), Set.of());
        if (!allowed.contains(channel.getChannelName())) {
            throw new BusinessRuleException(ErrorCode.INVALID_TYPE_CHANNEL,
                    type.getTypeName() + " cannot be made through " + channel.getChannelName());
        }
    }

    private void checkNotFuture(LocalDateTime transactionDate) {
        LocalDateTime latestAllowed = LocalDateTime.now(clock).plusMinutes(properties.futureToleranceMinutes());
        if (transactionDate.isAfter(latestAllowed)) {
            throw new BusinessRuleException(ErrorCode.FUTURE_DATE,
                    "Transaction date " + transactionDate + " is in the future");
        }
    }
}
