package za.co.mindworx.wm03.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.mindworx.wm03.domain.Account;
import za.co.mindworx.wm03.domain.AuditAction;
import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.FraudAlert;
import za.co.mindworx.wm03.domain.RiskLevel;
import za.co.mindworx.wm03.domain.TransactionStatus;
import za.co.mindworx.wm03.fraud.FraudAssessment;
import za.co.mindworx.wm03.fraud.FraudDetectionEngine;
import za.co.mindworx.wm03.repository.AccountRepository;
import za.co.mindworx.wm03.repository.BankTransactionRepository;
import za.co.mindworx.wm03.repository.RiskLevelRepository;
import za.co.mindworx.wm03.repository.TransactionStatusRepository;
import za.co.mindworx.wm03.web.dto.PageResponse;
import za.co.mindworx.wm03.web.dto.TransactionRequest;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * Processes transactions, following the WA0101 sequence diagram "Submit a transaction".
 *
 * @author MANDLA_JIANE
 */
@Service
public class TransactionService {

    private static final Logger log = LoggerFactory.getLogger(TransactionService.class);
    private static final String REFERENCE_PREFIX = "SB";

    /** Largest page an account listing returns, larger requests are capped (US-05, feedback S-04). */
    public static final int MAX_PAGE_SIZE = 100;

    private final TransactionValidator validator;
    private final FraudDetectionEngine engine;
    private final AlertService alertService;
    private final AuditService auditService;
    private final BankTransactionRepository transactions;
    private final AccountRepository accounts;
    private final TransactionStatusRepository statuses;
    private final RiskLevelRepository riskLevels;

    /**
     * Creates the transaction service.
     *
     * @param validator    business checks on the request
     * @param engine       runs the fraud rules
     * @param alertService raises alerts and finds them for responses
     * @param auditService writes the audit row for each new transaction
     * @param transactions transaction reads, inserts and the reference sequence
     * @param accounts     account lookups for the account listing
     * @param statuses     transaction status lookups
     * @param riskLevels   risk level lookups
     */
    public TransactionService(TransactionValidator validator, FraudDetectionEngine engine,
            AlertService alertService, AuditService auditService, BankTransactionRepository transactions,
            AccountRepository accounts, TransactionStatusRepository statuses, RiskLevelRepository riskLevels) {
        this.validator = validator;
        this.engine = engine;
        this.alertService = alertService;
        this.auditService = auditService;
        this.transactions = transactions;
        this.accounts = accounts;
        this.statuses = statuses;
        this.riskLevels = riskLevels;
    }

    /**
     * Validates, checks for fraud, stores and returns a new transaction (US-01, EP-02). Everything
     * happens in one database transaction, so a failure part way leaves nothing behind. The fraud
     * rules run before the insert, so the account history they read does not include the new row.
     * Before the rules run the account is locked until commit (BUG-01), so two transactions on the
     * same account are checked one after the other and each one counts the other.
     * A flagged transaction is still stored and returned with 201 (WA0101 Q-05), together with
     * the alert raised for it (US-11). The transaction and the alert each get an audit row in the
     * same database transaction (US-15).
     *
     * @param request the request body, already checked by Bean Validation
     * @return the stored transaction with its new SB reference
     * @throws BusinessRuleException when a business check fails
     */
    @Transactional
    public TransactionResponse process(TransactionRequest request) {
        ValidatedTransaction valid = validator.validate(request);
        transactions.lockAccount(valid.account().getAccountId());
        String reference = REFERENCE_PREFIX + transactions.nextReferenceNumber();
        BankTransaction tx = new BankTransaction(reference, valid.account(), valid.transactionType(),
                valid.channel(), valid.location(), request.transactionDate(), request.amountZar().setScale(2));
        FraudAssessment assessment = engine.evaluate(tx);
        tx.recordOutcome(status(assessment.statusName()), riskLevel(assessment.riskLevel()));
        transactions.save(tx);
        auditService.record(AuditService.BANK_TRANSACTION, reference, AuditAction.INSERT, null, null, auditValues(tx));
        FraudAlert alert = null;
        if (assessment.flagged()) {
            alert = alertService.raise(tx, assessment);
        }
        log.debug("Stored transaction {} on account {}, status {}", reference, request.accountNumber(),
                assessment.statusName());
        return TransactionResponse.from(tx, alert);
    }

    /**
     * Looks up one transaction by its SB reference (US-04).
     *
     * @param reference the SB reference
     * @return the transaction
     * @throws NotFoundException with TRANSACTION_NOT_FOUND when the reference is unknown
     */
    @Transactional(readOnly = true)
    public TransactionResponse findByReference(String reference) {
        BankTransaction tx = transactions.findWithDetailsByTransactionId(reference)
                .orElseThrow(() -> new NotFoundException(ErrorCode.TRANSACTION_NOT_FOUND,
                        "Transaction " + reference + " does not exist"));
        return TransactionResponse.from(tx, alertService.findForTransaction(reference).orElse(null));
    }

    /**
     * Lists the transactions of one account, newest first (US-05).
     *
     * @param accountNumber the 10 digit account number
     * @param page          the page number, starting at 0
     * @param size          the page size, capped at {@value #MAX_PAGE_SIZE}
     * @return one page of transactions
     * @throws NotFoundException with ACCOUNT_NOT_FOUND when the account is unknown
     */
    @Transactional(readOnly = true)
    public PageResponse<TransactionResponse> listForAccount(String accountNumber, int page, int size) {
        Account account = accounts.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new NotFoundException(ErrorCode.ACCOUNT_NOT_FOUND,
                        "Account " + accountNumber + " does not exist"));
        PageRequest pageRequest = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE));
        Page<BankTransaction> found =
                transactions.findByAccountOrderByTransactionDateDescTransactionIdDesc(account, pageRequest);
        Map<String, FraudAlert> alertsByReference = alertService.findForTransactions(found.getContent());
        return PageResponse.from(found,
                tx -> TransactionResponse.from(tx, alertsByReference.get(tx.getTransactionId())));
    }

    /** The values written to audit_log.new_value for a new transaction. */
    private static Map<String, Object> auditValues(BankTransaction tx) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("reference", tx.getTransactionId());
        values.put("accountNumber", tx.getAccount().getAccountNumber());
        values.put("transactionType", tx.getTransactionType().getTypeName());
        values.put("channel", tx.getChannel().getChannelName());
        values.put("city", tx.getLocation().getCity());
        values.put("transactionDate", tx.getTransactionDate());
        values.put("amountZar", tx.getAmountZar());
        values.put("status", tx.getStatus().getStatusName());
        values.put("riskLevel", tx.getRiskLevel().getLevelName());
        return values;
    }

    private TransactionStatus status(String name) {
        return statuses.findByStatusName(name)
                .orElseThrow(() -> new IllegalStateException("transaction_status row missing: " + name));
    }

    private RiskLevel riskLevel(String name) {
        return riskLevels.findByLevelName(name)
                .orElseThrow(() -> new IllegalStateException("risk_level row missing: " + name));
    }
}
