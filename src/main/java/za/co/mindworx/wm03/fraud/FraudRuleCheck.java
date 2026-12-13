package za.co.mindworx.wm03.fraud;

import java.util.Optional;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;

/**
 * One fraud rule. Implementations are Spring components and are found by the engine automatically.
 *
 * @author MANDLA_JIANE
 */
public interface FraudRuleCheck {

    /**
     * Returns the rule code this check implements.
     *
     * @return the {@code fraud_rule.rule_code} this check implements, for example VEL_LIMIT
     */
    String ruleCode();

    /**
     * Checks a new transaction that has not been saved yet.
     *
     * @param transaction the new transaction
     * @param rule        the rule row, holding the current threshold
     * @return a breach when the rule is broken, otherwise empty
     */
    Optional<RuleBreach> check(BankTransaction transaction, FraudRule rule);
}
