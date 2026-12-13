package za.co.mindworx.wm03.fraud;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;

/**
 * HIGH_AMOUNT, any single transaction above the threshold, R25 000 in the seed data (US-08).
 * An amount equal to the threshold does not break the rule.
 *
 * @author MANDLA_JIANE
 */
@Component
public class HighAmountRule implements FraudRuleCheck {

    /** The rule code in {@code fraud_rule}. */
    public static final String CODE = "HIGH_AMOUNT";

    private static final Logger log = LoggerFactory.getLogger(HighAmountRule.class);

    /** Created by Spring, the rule needs no collaborators. */
    public HighAmountRule() {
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
        if (transaction.getAmountZar().compareTo(rule.getThresholdValue()) > 0) {
            return Optional.of(new RuleBreach(rule.getRuleId(), CODE, transaction.getAmountZar()));
        }
        return Optional.empty();
    }
}
