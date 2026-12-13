package za.co.mindworx.wm03.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import za.co.mindworx.wm03.domain.AlertStatus;
import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;
import za.co.mindworx.wm03.fraud.FraudAssessment;
import za.co.mindworx.wm03.fraud.RuleBreach;
import za.co.mindworx.wm03.repository.AppUserRepository;
import za.co.mindworx.wm03.repository.FraudAlertRepository;
import za.co.mindworx.wm03.repository.FraudRuleRepository;
import za.co.mindworx.wm03.support.TestData;
import za.co.mindworx.wm03.web.dto.AlertResponse;

/**
 * US-11 to US-14, raising and working alerts, with the audit row for each change.
 */
@ExtendWith(MockitoExtension.class)
class AlertServiceTest {

    @Mock
    private FraudAlertRepository alerts;
    @Mock
    private FraudRuleRepository rules;
    @Mock
    private AppUserRepository users;
    @Mock
    private AuditService audit;

    private AlertService service;
    private final BankTransaction tx = flagged();

    private static BankTransaction flagged() {
        BankTransaction t = TestData.transaction("International Payment", "Durban", TestData.now(), "30000");
        t.recordOutcome(TestData.status("Flagged"), TestData.risk("High"));
        return t;
    }

    private FraudAlert storedAlert(long id) {
        FraudAlert alert = new FraudAlert(tx, TestData.now().minusHours(1));
        ReflectionTestUtils.setField(alert, "alertId", id);
        when(alerts.findWithDetailsByAlertId(id)).thenReturn(Optional.of(alert));
        return alert;
    }

    @BeforeEach
    void setUp() {
        service = new AlertService(alerts, rules, users, audit, TestData.fixedClock());
    }

    @Test
    @DisplayName("Raising stores one OPEN alert with one rule row per breach and audits it")
    void raiseStoresAlertWithBrokenRules() {
        when(rules.getReferenceById((short) 3)).thenReturn(TestData.rule(3, "HIGH_AMOUNT", "25000"));
        when(rules.getReferenceById((short) 4)).thenReturn(TestData.rule(4, "INTL_HIGH_RISK", "10000"));
        when(alerts.save(any())).thenAnswer(i -> {
            FraudAlert saved = i.getArgument(0);
            ReflectionTestUtils.setField(saved, "alertId", 11L);
            return i.getArgument(0);
        });
        FraudAssessment assessment = new FraudAssessment(List.of(
                new RuleBreach((short) 3, "HIGH_AMOUNT", new BigDecimal("30000")),
                new RuleBreach((short) 4, "INTL_HIGH_RISK", new BigDecimal("30000"))));

        FraudAlert alert = service.raise(tx, assessment);

        assertThat(alert.getAlertStatus()).isEqualTo(AlertStatus.OPEN);
        assertThat(alert.getRaisedAt()).isEqualTo(TestData.now());
        assertThat(alert.getBrokenRules()).extracting(r -> r.getRule().getRuleCode()).containsExactly("HIGH_AMOUNT", "INTL_HIGH_RISK");
        verify(audit).record(eq(AuditService.FRAUD_ALERT), eq("11"), eq(AuditAction.INSERT), isNull(), isNull(), any());
    }

    @Test
    @DisplayName("Assigning moves the alert to INVESTIGATING and audits the analyst as the user")
    void assignToAnalyst() {
        storedAlert(5L);
        when(users.findByUsername("analyst.one")).thenReturn(Optional.of(TestData.user(1L, "analyst.one", "FRAUD_ANALYST")));

        AlertResponse response = service.assign(5L, "analyst.one");

        assertThat(response.alertStatus()).isEqualTo("INVESTIGATING");
        assertThat(response.assignedTo()).isEqualTo("analyst.one");
        ArgumentCaptor<Map<String, Object>> before = ArgumentCaptor.captor();
        ArgumentCaptor<Map<String, Object>> after = ArgumentCaptor.captor();
        verify(audit).record(eq(AuditService.FRAUD_ALERT), eq("5"), eq(AuditAction.UPDATE), eq(1L), before.capture(), after.capture());
        assertThat(before.getValue()).containsEntry("alertStatus", "OPEN");
        assertThat(after.getValue()).containsEntry("alertStatus", "INVESTIGATING").containsEntry("assignedTo", "analyst.one");
    }

    @Test
    void assignRefusesUnknownAlertUserAndNonAnalyst() {
        when(alerts.findWithDetailsByAlertId(99L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assign(99L, "analyst.one")).isInstanceOf(NotFoundException.class)
                .extracting(e -> ((NotFoundException) e).getCode()).isEqualTo(ErrorCode.ALERT_NOT_FOUND);

        storedAlert(5L);
        when(users.findByUsername("nobody")).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.assign(5L, "nobody")).isInstanceOf(NotFoundException.class)
                .extracting(e -> ((NotFoundException) e).getCode()).isEqualTo(ErrorCode.USER_NOT_FOUND);

        when(users.findByUsername("ops.admin")).thenReturn(Optional.of(TestData.user(3L, "ops.admin", "ADMIN")));
        assertThatThrownBy(() -> service.assign(5L, "ops.admin")).isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getCode()).isEqualTo(ErrorCode.USER_NOT_ANALYST);
        verify(audit, never()).record(any(), any(), any(), any(), any(), any());
    }

    @Test
    @DisplayName("Closing sets the outcome and resolved_at from the clock, the assigned analyst is the audit user")
    void closeAssignedAlert() {
        FraudAlert alert = storedAlert(5L);
        alert.assignTo(TestData.user(1L, "analyst.one", "FRAUD_ANALYST"));

        AlertResponse response = service.close(5L, "CLOSED_FALSE_POSITIVE");

        assertThat(response.alertStatus()).isEqualTo("CLOSED_FALSE_POSITIVE");
        assertThat(response.resolvedAt()).isEqualTo(TestData.now());
        verify(audit).record(eq(AuditService.FRAUD_ALERT), eq("5"), eq(AuditAction.UPDATE), eq(1L), any(), any());
    }

    @Test
    void closeOpenAlertHasNoAuditUser() {
        storedAlert(6L);

        service.close(6L, "CLOSED_FRAUD");

        verify(audit).record(eq(AuditService.FRAUD_ALERT), eq("6"), eq(AuditAction.UPDATE), isNull(), any(), any());
    }

    @Test
    @DisplayName("A closed alert cannot be closed or assigned again (ALERT_ALREADY_CLOSED)")
    void closedAlertIsFinal() {
        FraudAlert alert = storedAlert(7L);
        alert.close(AlertStatus.CLOSED_FRAUD, TestData.now());

        assertThatThrownBy(() -> service.close(7L, "CLOSED_FALSE_POSITIVE")).isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getCode()).isEqualTo(ErrorCode.ALERT_ALREADY_CLOSED);
        when(users.findByUsername("analyst.one")).thenReturn(Optional.of(TestData.user(1L, "analyst.one", "FRAUD_ANALYST")));
        assertThatThrownBy(() -> service.assign(7L, "analyst.one")).isInstanceOf(BusinessRuleException.class)
                .extracting(e -> ((BusinessRuleException) e).getCode()).isEqualTo(ErrorCode.ALERT_ALREADY_CLOSED);
    }

    @Test
    void noTransactionsMeansNoAlertQuery() {
        assertThat(service.findForTransactions(List.of())).isEmpty();
        verify(alerts, never()).findByTransactionIn(any());
    }
}
