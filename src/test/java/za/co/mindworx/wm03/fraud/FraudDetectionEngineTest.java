package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.FraudRuleRepository;
import za.co.mindworx.wm03.support.TestData;

/**
 * EP-02 engine. Only active rules run, each through the check with the same code (US-06, US-10).
 */
@ExtendWith(MockitoExtension.class)
class FraudDetectionEngineTest {

    @Mock
    private FraudRuleRepository rules;

    private final BankTransaction tx = TestData.transaction("EFT Payment", "Durban", TestData.now(), "100");

    private static FraudRuleCheck check(String code, RuleBreach result) {
        FraudRuleCheck check = mock(FraudRuleCheck.class);
        when(check.ruleCode()).thenReturn(code);
        if (result != null) {
            when(check.check(any(), any())).thenReturn(Optional.of(result));
        }
        return check;
    }

    @Test
    @DisplayName("Breaches from every active rule are collected in rule order")
    void collectsBreachesFromActiveRules() {
        RuleBreach vel = new RuleBreach((short) 1, "VEL_LIMIT", BigDecimal.valueOf(6));
        RuleBreach high = new RuleBreach((short) 3, "HIGH_AMOUNT", BigDecimal.valueOf(30000));
        FraudRuleCheck velCheck = check("VEL_LIMIT", vel);
        FraudRuleCheck highCheck = check("HIGH_AMOUNT", high);
        when(rules.findByActiveTrueOrderByRuleId()).thenReturn(List.of(
                TestData.rule(1, "VEL_LIMIT", "5"), TestData.rule(3, "HIGH_AMOUNT", "25000")));

        FraudAssessment assessment = new FraudDetectionEngine(List.of(highCheck, velCheck), rules).evaluate(tx);

        assertThat(assessment.breaches()).containsExactly(vel, high);
        assertThat(assessment.riskLevel()).isEqualTo("High");
    }

    @Test
    @DisplayName("A check whose rule is switched off is not called (US-10)")
    void inactiveRuleIsNotEvaluated() {
        FraudRuleCheck velCheck = check("VEL_LIMIT", null);
        FraudRuleCheck highCheck = check("HIGH_AMOUNT", null);
        FraudRule onlyVelocity = TestData.rule(1, "VEL_LIMIT", "5");
        when(rules.findByActiveTrueOrderByRuleId()).thenReturn(List.of(onlyVelocity));
        when(velCheck.check(tx, onlyVelocity)).thenReturn(Optional.empty());

        FraudAssessment assessment = new FraudDetectionEngine(List.of(velCheck, highCheck), rules).evaluate(tx);

        assertThat(assessment.flagged()).isFalse();
        verify(highCheck, never()).check(any(), any());
    }

    @Test
    @DisplayName("An active rule row without a check class is skipped, the transaction still goes through")
    void unknownRuleCodeIsSkipped() {
        when(rules.findByActiveTrueOrderByRuleId()).thenReturn(List.of(TestData.rule(9, "NEW_RULE", "1")));

        FraudAssessment assessment = new FraudDetectionEngine(List.of(check("VEL_LIMIT", null)), rules).evaluate(tx);

        assertThat(assessment.breaches()).isEmpty();
    }

    @Test
    @DisplayName("Rules are read again on every evaluation, so a change in the table applies at once")
    void rulesAreReadOnEveryCall() {
        when(rules.findByActiveTrueOrderByRuleId()).thenReturn(List.of());
        FraudDetectionEngine engine = new FraudDetectionEngine(List.of(), rules);

        engine.evaluate(tx);
        engine.evaluate(tx);

        verify(rules, org.mockito.Mockito.times(2)).findByActiveTrueOrderByRuleId();
    }
}
