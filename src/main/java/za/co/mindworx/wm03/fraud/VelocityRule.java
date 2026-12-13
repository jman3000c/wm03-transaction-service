package za.co.mindworx.wm03.fraud;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.config.FraudProperties;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.BankTransactionRepository;

/**
 * VEL_LIMIT, more transactions on one account inside the velocity window than the threshold allows
 * (US-06). With the seed threshold of 5 and a 10 minute window, the 6th transaction within 10
 * minutes breaks the rule.
 *
 * <p>The window runs from {@code fraud.velocity-window-minutes} before the new transaction's date up
 * to that date, both ends included. The new transaction is not saved yet, so it is added to the
 * stored count.</p>
 *
 * @author MANDLA_JIANE
 */
@Component
public class VelocityRule implements FraudRuleCheck {

    /** The rule code in {@code fraud_rule}. */
    public static final String CODE = "VEL_LIMIT";

    private static final Logger log = LoggerFactory.getLogger(VelocityRule.class);

    private final BankTransactionRepository transactions;
    private final FraudProperties properties;

    /**
     * Creates the velocity rule.
     *
     * @param transactions counts the account's recent transactions
     * @param properties   holds the window length
     */
    public VelocityRule(BankTransactionRepository transactions, FraudProperties properties) {
        this.transactions = transactions;
        this.properties = properties;
    }

    @Override
    public String ruleCode() {
        return CODE;
    }

    @Override
    public Optional<RuleBreach> check(BankTransaction transaction, FraudRule rule) {
        if (rule.getThresholdValue() == null) {
            log.warn("{} has no threshold_value and was skipped", CODE);
            return Optional.empty();
        }
        LocalDateTime to = transaction.getTransactionDate();
        LocalDateTime from = to.minusMinutes(properties.velocityWindowMinutes());
        long count = transactions.countByAccountAndTransactionDateBetween(transaction.getAccount(), from, to) + 1;
        if (BigDecimal.valueOf(count).compareTo(rule.getThresholdValue()) > 0) {
            return Optional.of(new RuleBreach(rule.getRuleId(), CODE, BigDecimal.valueOf(count)));
        }
        return Optional.empty();
    }
}
