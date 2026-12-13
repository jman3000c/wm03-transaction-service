package za.co.mindworx.wm03.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.inOrder;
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
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;
import za.co.mindworx.wm03.fraud.FraudAssessment;
import za.co.mindworx.wm03.fraud.FraudDetectionEngine;
import za.co.mindworx.wm03.fraud.RuleBreach;
import za.co.mindworx.wm03.repository.AccountRepository;
import za.co.mindworx.wm03.repository.BankTransactionRepository;
import za.co.mindworx.wm03.repository.RiskLevelRepository;
import za.co.mindworx.wm03.repository.TransactionStatusRepository;
import za.co.mindworx.wm03.support.TestData;
import za.co.mindworx.wm03.web.dto.PageResponse;
import za.co.mindworx.wm03.web.dto.TransactionRequest;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * US-01, US-04, US-05 and the fraud and audit calls made while processing.
 */
@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionValidator validator;
    @Mock
    private FraudDetectionEngine engine;
    @Mock
    private AlertService alertService;
    @Mock
    private AuditService auditService;
    @Mock
    private BankTransactionRepository transactions;
    @Mock
    private AccountRepository accounts;
    @Mock
    private TransactionStatusRepository statuses;
    @Mock
    private RiskLevelRepository riskLevels;

    private TransactionService service;

    private final TransactionRequest request = new TransactionRequest("4163100814", "EFT Payment", "Branch", "Durban",
            TestData.now().minusMinutes(1), new BigDecimal("1500.5"));

    @BeforeEach
    void setUp() {
        service = new TransactionService(validator, engine, alertService, auditService, transactions, accounts, statuses, riskLevels);
        lenient().when(validator.validate(request)).thenReturn(new ValidatedTransaction(TestData.account(),
                TestData.type(4, "EFT Payment"), TestData.channel(2, "Branch"), TestData.location(1, "Durban")));
        lenient().when(transactions.nextReferenceNumber()).thenReturn(200123L);
        lenient().when(statuses.findByStatusName(any())).thenAnswer(i -> Optional.of(TestData.status(i.getArgument(0))));
        lenient().when(riskLevels.findByLevelName(any())).thenAnswer(i -> Optional.of(TestData.risk(i.getArgument(0))));
    }

    @Test
    @DisplayName("A clean transaction is stored as Success, Low with reference SB plus the sequence number")
    void cleanTransactionIsStoredWithServerReference() {
        when(engine.evaluate(any())).thenReturn(new FraudAssessment(List.of()));

        TransactionResponse response = service.process(request);

        assertThat(response.reference()).isEqualTo("SB200123");
        assertThat(response.status()).isEqualTo("Success");
        assertThat(response.riskLevel()).isEqualTo("Low");
        assertThat(response.alert()).isNull();
        assertThat(response.amountZar()).hasToString("1500.50");
        verify(transactions).save(any(BankTransaction.class));
        verify(alertService, never()).raise(any(), any());
    }

    @Test
    @DisplayName("A flagged transaction is still stored, an alert is raised and returned (Q-05, US-11)")
    void flaggedTransactionRaisesAnAlert() {
        FraudAssessment assessment = new FraudAssessment(List.of(new RuleBreach((short) 3, "HIGH_AMOUNT", BigDecimal.TEN)));
        when(engine.evaluate(any())).thenReturn(assessment);
        FraudAlert alert = new FraudAlert(TestData.transaction("EFT Payment", "Durban", TestData.now(), "10"), TestData.now());
        when(alertService.raise(any(), eq(assessment))).thenReturn(alert);

        TransactionResponse response = service.process(request);

        assertThat(response.status()).isEqualTo("Flagged");
        assertThat(response.riskLevel()).isEqualTo("Medium");
        assertThat(response.alert()).isNotNull();
        verify(transactions).save(any(BankTransaction.class));
    }

    @Test
    @DisplayName("Every new transaction writes one audit INSERT row with no user (US-15)")
    void newTransactionIsAudited() {
        when(engine.evaluate(any())).thenReturn(new FraudAssessment(List.of()));

        service.process(request);

        ArgumentCaptor<Map<String, Object>> values = ArgumentCaptor.captor();
        verify(auditService).record(eq(AuditService.BANK_TRANSACTION), eq("SB200123"), eq(AuditAction.INSERT), isNull(), isNull(),
                values.capture());
        assertThat(values.getValue()).containsEntry("status", "Success").containsEntry("accountNumber", "4163100814");
    }

    @Test
    void fraudRulesSeeTheTransactionBeforeItIsSaved() {
        when(engine.evaluate(any())).thenAnswer(i -> {
            BankTransaction tx = i.getArgument(0);
            assertThat(tx.isNew()).isTrue();
            assertThat(tx.getStatus()).isNull();
            return new FraudAssessment(List.of());
        });

        service.process(request);
    }

    @Test
    @DisplayName("BUG-01 the account is locked after validation and before the fraud rules read its history")
    void accountIsLockedBeforeTheFraudRules() {
        when(engine.evaluate(any())).thenReturn(new FraudAssessment(List.of()));

        service.process(request);

        InOrder order = inOrder(validator, transactions, engine);
        order.verify(validator).validate(request);
        order.verify(transactions).lockAccount(1L);
        order.verify(engine).evaluate(any());
        order.verify(transactions).save(any(BankTransaction.class));
    }

    @Test
    void unknownReferenceIsNotFound() {
        when(transactions.findWithDetailsByTransactionId("SB999999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findByReference("SB999999"))
                .isInstanceOf(NotFoundException.class)
                .extracting(e -> ((NotFoundException) e).getCode()).isEqualTo(ErrorCode.TRANSACTION_NOT_FOUND);
    }

    @Test
    @DisplayName("A page size above 100 is capped at 100 (US-05)")
    void pageSizeIsCapped() {
        when(accounts.findByAccountNumber("4163100814")).thenReturn(Optional.of(TestData.account()));
        when(transactions.findByAccountOrderByTransactionDateDescTransactionIdDesc(any(), any()))
                .thenAnswer(i -> new PageImpl<BankTransaction>(List.of(), (Pageable) i.getArgument(1), 0));
        when(alertService.findForTransactions(any())).thenReturn(Map.of());

        PageResponse<TransactionResponse> page = service.listForAccount("4163100814", 2, 500);

        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(transactions).findByAccountOrderByTransactionDateDescTransactionIdDesc(any(), pageable.capture());
        assertThat(pageable.getValue()).isEqualTo(PageRequest.of(2, 100));
        assertThat(page.size()).isEqualTo(100);
    }

    @Test
    void unknownAccountListingIsNotFound() {
        when(accounts.findByAccountNumber("1111111111")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listForAccount("1111111111", 0, 20))
                .isInstanceOf(NotFoundException.class)
                .extracting(e -> ((NotFoundException) e).getCode()).isEqualTo(ErrorCode.ACCOUNT_NOT_FOUND);
        verify(auditService, never()).record(any(), any(), any(), any(), any(), anyMap());
    }
}
