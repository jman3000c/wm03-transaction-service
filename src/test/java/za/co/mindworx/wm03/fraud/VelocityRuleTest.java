package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.BankTransactionRepository;
import za.co.mindworx.wm03.support.TestData;

/**
 * US-06 VEL_LIMIT, more than 5 transactions on one account in 10 minutes, the new one included.
 */
@ExtendWith(MockitoExtension.class)
class VelocityRuleTest {

    @Mock
    private BankTransactionRepository transactions;

    private final FraudRule limit = TestData.rule(1, "VEL_LIMIT", "5");

    private VelocityRule rule() {
        return new VelocityRule(transactions, TestData.PROPERTIES);
    }

    @ParameterizedTest(name = "{0} stored in the window plus the new one gives {1}, breach {2}")
    @CsvSource({"0, 1, false", "3, 4, false", "4, 5, false", "5, 6, true", "9, 10, true"})
    void countIncludesTheNewTransaction(long stored, int total, boolean breaks) {
        BankTransaction tx = TestData.transaction("EFT Payment", "Durban", TestData.now(), "100");
        when(transactions.countByAccountAndTransactionDateBetween(any(), any(), any())).thenReturn(stored);

        var breach = rule().check(tx, limit);

        assertThat(breach.isPresent()).isEqualTo(breaks);
        breach.ifPresent(b -> assertThat(b.observedValue()).isEqualByComparingTo(String.valueOf(total)));
    }

    @Test
    @DisplayName("The window runs from 10 minutes before the transaction date up to that date")
    void windowIsTenMinutesEndingAtTheTransaction() {
        LocalDateTime date = LocalDateTime.of(2026, 9, 1, 9, 10);
        BankTransaction tx = TestData.transaction("EFT Payment", "Durban", date, "100");

        rule().check(tx, limit);

        verify(transactions).countByAccountAndTransactionDateBetween(eq(tx.getAccount()), eq(date.minusMinutes(10)), eq(date));
    }

    @Test
    void missingThresholdSkipsTheRuleWithoutQueryingTheDatabase() {
        var breach = rule().check(TestData.transaction("EFT Payment", "Durban", TestData.now(), "100"),
                TestData.rule(1, "VEL_LIMIT", null));

        assertThat(breach).isEmpty();
        verifyNoInteractions(transactions);
    }
}
