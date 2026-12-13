package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * WA0101 Q-05 mapping of breaches to status and risk level.
 */
class FraudAssessmentTest {

    private static List<RuleBreach> breaches(int n) {
        List<RuleBreach> list = new ArrayList<>();
        for (int i = 1; i <= n; i++) {
            list.add(new RuleBreach((short) i, "RULE_" + i, BigDecimal.ONE));
        }
        return list;
    }

    @ParameterizedTest(name = "{0} breaches give {1} and {2}")
    @CsvSource({"0, Success, Low, false", "1, Flagged, Medium, true", "2, Flagged, High, true", "4, Flagged, High, true"})
    void breachCountMapsToStatusAndRisk(int count, String status, String risk, boolean flagged) {
        FraudAssessment assessment = new FraudAssessment(breaches(count));

        assertThat(assessment.statusName()).isEqualTo(status);
        assertThat(assessment.riskLevel()).isEqualTo(risk);
        assertThat(assessment.flagged()).isEqualTo(flagged);
    }

    @Test
    @DisplayName("The breach list cannot change after the assessment is made")
    void breachesAreCopiedAndReadOnly() {
        List<RuleBreach> source = breaches(1);
        FraudAssessment assessment = new FraudAssessment(source);

        source.add(new RuleBreach((short) 9, "LATE", BigDecimal.ONE));

        assertThat(assessment.breaches()).hasSize(1);
        assertThatThrownBy(() -> assessment.breaches().add(null)).isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void emptyListIsAllowed() {
        assertThat(new FraudAssessment(Collections.emptyList()).breaches()).isEmpty();
    }
}
