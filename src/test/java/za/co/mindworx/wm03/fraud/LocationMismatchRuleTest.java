package za.co.mindworx.wm03.fraud;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudRule;
import za.co.mindworx.wm03.repository.BankTransactionRepository;
import za.co.mindworx.wm03.support.TestData;

/**
 * US-07 LOC_MISMATCH, the previous transaction on the account in another city within 60 minutes.
 */
@ExtendWith(MockitoExtension.class)
class LocationMismatchRuleTest {

    private static final LocalDateTime AT = LocalDateTime.of(2026, 9, 2, 10, 30);

    @Mock
    private BankTransactionRepository transactions;

    private final FraudRule rule = TestData.rule(2, "LOC_MISMATCH", null);

    private LocationMismatchRule check() {
        return new LocationMismatchRule(transactions, TestData.PROPERTIES);
    }

    private BankTransaction previous(int locationId, String city, LocalDateTime date) {
        return new BankTransaction("SB200099", TestData.account(), TestData.type(1, "EFT Payment"),
                TestData.channel(1, "Branch"), TestData.location(locationId, city), date, BigDecimal.TEN);
    }

    private void lastTransactionIs(BankTransaction tx) {
        when(transactions.findFirstByAccountAndTransactionDateBetweenOrderByTransactionDateDescTransactionIdDesc(any(), any(), any()))
                .thenReturn(Optional.ofNullable(tx));
    }

    @Test
    @DisplayName("Durban then Cape Town 30 minutes later breaks LOC_MISMATCH with observed value 30")
    void otherCityInsideTheWindowBreaks() {
        lastTransactionIs(previous(1, "Durban", AT.minusMinutes(30)));
        BankTransaction capeTown = new BankTransaction("SB200100", TestData.account(), TestData.type(1, "EFT Payment"),
                TestData.channel(1, "Branch"), TestData.location(2, "Cape Town"), AT, BigDecimal.TEN);

        var breach = check().check(capeTown, rule);

        assertThat(breach).hasValueSatisfying(b -> {
            assertThat(b.ruleCode()).isEqualTo("LOC_MISMATCH");
            assertThat(b.observedValue()).isEqualByComparingTo("30");
        });
    }

    @Test
    void sameCityNeverBreaks() {
        lastTransactionIs(previous(1, "Durban", AT.minusMinutes(5)));

        assertThat(check().check(TestData.transaction("EFT Payment", "Durban", AT, "10"), rule)).isEmpty();
    }

    @Test
    @DisplayName("The first transaction on an account never breaks the rule")
    void noPreviousTransactionPasses() {
        lastTransactionIs(null);

        assertThat(check().check(TestData.transaction("EFT Payment", "Durban", AT, "10"), rule)).isEmpty();
    }

    @Test
    @DisplayName("The lookup window is the 60 minutes before the transaction")
    void windowIsSixtyMinutes() {
        lastTransactionIs(null);
        BankTransaction tx = TestData.transaction("EFT Payment", "Durban", AT, "10");

        check().check(tx, rule);

        verify(transactions).findFirstByAccountAndTransactionDateBetweenOrderByTransactionDateDescTransactionIdDesc(
                eq(tx.getAccount()), eq(AT.minusMinutes(60)), eq(AT));
    }
}
