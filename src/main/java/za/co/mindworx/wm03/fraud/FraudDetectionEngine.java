package za.co.mindworx.wm03.fraud;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.FraudRuleRepository;

/**
 * Runs the active fraud rules against a new transaction (EP-02).
 *
 * @author MANDLA_JIANE
 */
@Component
public class FraudDetectionEngine {

    private static final Logger log = LoggerFactory.getLogger(FraudDetectionEngine.class);

    private final Map<String, FraudRuleCheck> checksByCode;
    private final FraudRuleRepository rules;

    /**
     * Creates the fraud detection engine.
     *
     * @param checks every {@link FraudRuleCheck} component, collected by Spring
     * @param rules  reads the rule rows
     */
    public FraudDetectionEngine(List<FraudRuleCheck> checks, FraudRuleRepository rules) {
        this.checksByCode = checks.stream()
                .collect(Collectors.toUnmodifiableMap(FraudRuleCheck::ruleCode, Function.identity()));
        this.rules = rules;
    }

    /**
     * Checks a transaction against every rule that is switched on. Rules are read from the table
     * on every call, so a threshold changed or a rule switched off in the database applies to the
     * next transaction (US-10). An active rule with no check class is logged and skipped, so a
     * rule row added before its code is released cannot stop transactions.
     *
     * @param transaction the new transaction, not saved yet
     * @return the breaches found, possibly none
     */
    public FraudAssessment evaluate(BankTransaction transaction) {
        List<RuleBreach> breaches = new ArrayList<>();
        for (FraudRule rule : rules.findByActiveTrueOrderByRuleId()) {
            FraudRuleCheck check = checksByCode.get(rule.getRuleCode());
            if (check == null) {
                log.warn("Active fraud rule {} has no check class and was skipped", rule.getRuleCode());
                continue;
            }
            check.check(transaction, rule).ifPresent(breaches::add);
        }
        return new FraudAssessment(breaches);
    }
}
