package za.co.mindworx.wm03.web.dto;

import java.math.BigDecimal;

import za.co.mindworx.wm03.domain.FraudAlertRule;

/**
 * One broken rule in a response.
 *
 * @param ruleCode      for example VEL_LIMIT
 * @param observedValue the count for VEL_LIMIT, minutes since the previous transaction for
 *                      LOC_MISMATCH, the amount for HIGH_AMOUNT and INTL_HIGH_RISK
 * @author MANDLA_JIANE
 */
public record RuleResult(String ruleCode, BigDecimal observedValue) {

    /**
     * Copies the given row into a response record.
     *
     * @param row a {@code fraud_alert_rule} row
     * @return the response entry
     */
    public static RuleResult from(FraudAlertRule row) {
        return new RuleResult(row.getRule().getRuleCode(), row.getObservedValue());
    }
}
