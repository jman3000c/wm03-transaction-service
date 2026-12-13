package za.co.mindworx.wm03.fraud;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.config.FraudProperties;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.BankTransactionRepository;

/**
 * LOC_MISMATCH, the account's previous transaction was made in a different city a short time before
 * (US-07, WA0101 Q-03). With the 60 minute window, Durban then Cape Town 30 minutes later breaks
 * the rule and the same pair 61 minutes apart does not. The first transaction on an account never
 * breaks it. The rule has no threshold, the window comes from {@code fraud.location-window-minutes}.
 *
 * @author MANDLA_JIANE
 */
@Component
public class LocationMismatchRule implements FraudRuleCheck {

    /** The rule code in {@code fraud_rule}. */
    public static final String CODE = "LOC_MISMATCH";

    private final BankTransactionRepository transactions;
    private final FraudProperties properties;

    /**
     * Creates the location mismatch rule.
     *
     * @param transactions finds the account's previous transaction
     * @param properties   holds the window length
     */
    public LocationMismatchRule(BankTransactionRepository transactions, FraudProperties properties) {
        this.transactions = transactions;
        this.properties = properties;
    }

    @Override
    public String ruleCode() {
        return CODE;
    }

    /**
     * {@inheritDoc}
     *
     * <p>The observed value is the number of whole minutes between the previous transaction and
     * this one.</p>
     */
    @Override
    public Optional<RuleBreach> check(BankTransaction transaction, FraudRule rule) {
        LocalDateTime to = transaction.getTransactionDate();
        LocalDateTime from = to.minusMinutes(properties.locationWindowMinutes());
        return transactions
                .findFirstByAccountAndTransactionDateBetweenOrderByTransactionDateDescTransactionIdDesc(
                        transaction.getAccount(), from, to)
                .filter(previous -> !previous.getLocation().getLocationId()
                        .equals(transaction.getLocation().getLocationId()))
                .map(previous -> new RuleBreach(rule.getRuleId(), CODE,
                        BigDecimal.valueOf(Duration.between(previous.getTransactionDate(), to).toMinutes())));
    }
}
