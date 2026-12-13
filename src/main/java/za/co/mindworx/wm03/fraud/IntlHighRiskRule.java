package za.co.mindworx.wm03.fraud;

import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.domain.TransactionType;

/**
 * INTL_HIGH_RISK, an International Payment above the threshold, R10 000 after the WM03 seed script
 * (US-09, WA0101 Q-04). Other types and an amount equal to the threshold do not break the rule.
 *
 * @author MANDLA_JIANE
 */
@Component
public class IntlHighRiskRule implements FraudRuleCheck {

    /** The rule code in {@code fraud_rule}. */
    public static final String CODE = "INTL_HIGH_RISK";

    private static final Logger log = LoggerFactory.getLogger(IntlHighRiskRule.class);

    /** Created by Spring, the rule needs no collaborators. */
    public IntlHighRiskRule() {
    }

    @Override
    public String ruleCode() {
        return CODE;
    }

    @Override
    public Optional<RuleBreach> check(BankTransaction transaction, FraudRule rule) {
        if (!TransactionType.INTERNATIONAL_PAYMENT.equals(transaction.getTransactionType().getTypeName())) {
            return Optional.empty();
        }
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
