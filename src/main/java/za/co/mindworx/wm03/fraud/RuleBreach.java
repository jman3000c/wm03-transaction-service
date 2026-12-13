package za.co.mindworx.wm03.fraud;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * A rule that a transaction broke, later stored as one {@code fraud_alert_rule} row (US-11).
 *
 * @param ruleId        the {@code fraud_rule} key, so the alert can link to the rule without
 *                      reading it again
 * @param ruleCode      the rule code, for example HIGH_AMOUNT
 * @param observedValue what was measured: the count for VEL_LIMIT, the minutes since the previous
 *                      transaction for LOC_MISMATCH and the amount for HIGH_AMOUNT and INTL_HIGH_RISK
 * @author MANDLA_JIANE
 */
public record RuleBreach(Short ruleId, String ruleCode, BigDecimal observedValue) {

    /**
     * Stores the observed value with 2 decimals, the scale of {@code fraud_alert_rule.observed_value},
     * so the POST response shows the same value as a later GET.
     */
    public RuleBreach {
        observedValue = observedValue.setScale(2, RoundingMode.HALF_UP);
    }
}
