package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.support.TestData;

/**
 * US-09 INTL_HIGH_RISK, an International Payment above the threshold (R10 000, WA0101 Q-04).
 */
class IntlHighRiskRuleTest {

    private final IntlHighRiskRule rule = new IntlHighRiskRule();
    private final FraudRule limit = TestData.rule(4, "INTL_HIGH_RISK", "10000.00");

    @Test
    @DisplayName("International Payment of R10 000.01 breaks INTL_HIGH_RISK")
    void internationalAboveThresholdBreaks() {
        var breach = rule.check(TestData.transaction("International Payment", "Durban", TestData.now(), "10000.01"), limit);

        assertThat(breach).hasValueSatisfying(b -> {
            assertThat(b.ruleCode()).isEqualTo("INTL_HIGH_RISK");
            assertThat(b.observedValue()).isEqualByComparingTo("10000.01");
        });
    }

    @Test
    @DisplayName("International Payment of exactly R10 000 does not break the rule")
    void internationalAtThresholdPasses() {
        assertThat(rule.check(TestData.transaction("International Payment", "Durban", TestData.now(), "10000.00"), limit)).isEmpty();
    }

    @ParameterizedTest(name = "{0} of R50 000 is not an international payment")
    @ValueSource(strings = {"EFT Payment", "Online Transfer", "POS Purchase", "Cash Deposit"})
    void otherTypesNeverBreak(String type) {
        assertThat(rule.check(TestData.transaction(type, "Durban", TestData.now(), "50000"), limit)).isEmpty();
    }

    @Test
    void missingThresholdIsSkipped() {
        FraudRule noThreshold = TestData.rule(4, "INTL_HIGH_RISK", null);

        assertThat(rule.check(TestData.transaction("International Payment", "Durban", TestData.now(), "99999"), noThreshold)).isEmpty();
    }
}
