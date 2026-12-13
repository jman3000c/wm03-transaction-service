package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.support.TestData;

/**
 * US-08 HIGH_AMOUNT, any transaction above the threshold (R25 000 in the seed data).
 */
class HighAmountRuleTest {

    private final HighAmountRule rule = new HighAmountRule();
    private final FraudRule limit = TestData.rule(3, "HIGH_AMOUNT", "25000.00");

    @Test
    @DisplayName("R25 000.01 breaks HIGH_AMOUNT and the observed value is the amount")
    void amountAboveThresholdBreaks() {
        var breach = rule.check(TestData.transaction("EFT Payment", "Durban", TestData.now(), "25000.01"), limit);

        assertThat(breach).hasValueSatisfying(b -> {
            assertThat(b.ruleCode()).isEqualTo("HIGH_AMOUNT");
            assertThat(b.ruleId()).isEqualTo((short) 3);
            assertThat(b.observedValue()).isEqualByComparingTo("25000.01");
        });
    }

    @ParameterizedTest(name = "R{0} does not break HIGH_AMOUNT")
    @ValueSource(strings = {"25000.00", "24999.99", "0.01"})
    void amountAtOrBelowThresholdPasses(String amount) {
        assertThat(rule.check(TestData.transaction("EFT Payment", "Durban", TestData.now(), amount), limit)).isEmpty();
    }

    @Test
    @DisplayName("A rule row without a threshold is skipped instead of failing the transaction")
    void missingThresholdIsSkipped() {
        FraudRule noThreshold = TestData.rule(3, "HIGH_AMOUNT", null);

        assertThat(rule.check(TestData.transaction("EFT Payment", "Durban", TestData.now(), "99999"), noThreshold)).isEmpty();
    }

    @Test
    void ruleCodeMatchesTheFraudRuleTable() {
        assertThat(rule.ruleCode()).isEqualTo("HIGH_AMOUNT");
    }

    @Test
    void observedValueIsStoredWithTwoDecimals() {
        var breach = rule.check(TestData.transaction("EFT Payment", "Durban", TestData.now(), "30000"), limit);

        assertThat(breach).map(RuleBreach::observedValue).map(BigDecimal::scale).hasValue(2);
    }
}
