package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * WA0103 R-05, observed values are kept with 2 decimals like fraud_alert_rule.observed_value.
 */
class RuleBreachTest {

    @ParameterizedTest(name = "{0} is stored as {1}")
    @CsvSource({"6, 6.00", "30000, 30000.00", "10000.5, 10000.50", "12.345, 12.35"})
    void observedValueHasTwoDecimals(String given, String stored) {
        RuleBreach breach = new RuleBreach((short) 1, "VEL_LIMIT", new BigDecimal(given));

        assertThat(breach.observedValue()).hasToString(stored);
    }
}
