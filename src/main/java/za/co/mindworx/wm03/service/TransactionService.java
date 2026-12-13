package za.co.mindworx.wm03.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import za.co.mindworx.wm03.domain.BankTransaction;
import za.co.mindworx.wm03.domain.RiskLevel;
import za.co.mindworx.wm03.domain.TransactionStatus;
import za.co.mindworx.wm03.repository.BankTransactionRepository;
import za.co.mindworx.wm03.repository.RiskLevelRepository;
import za.co.mindworx.wm03.repository.TransactionStatusRepository;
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

    private final TransactionValidator validator;
    private final BankTransactionRepository transactions;
    private final TransactionStatusRepository statuses;
    private final RiskLevelRepository riskLevels;

    /**
     * @param validator    business checks on the request
     * @param transactions transaction reads, inserts and the reference sequence
     * @param statuses     transaction status lookups
     * @param riskLevels   risk level lookups
     */
    public TransactionService(TransactionValidator validator, BankTransactionRepository transactions,
            TransactionStatusRepository statuses, RiskLevelRepository riskLevels) {
        this.validator = validator;
        this.transactions = transactions;
        this.statuses = statuses;
        this.riskLevels = riskLevels;
    }

    /**
     * Validates, stores and returns a new transaction (US-01). Everything happens in one database
     * transaction, so a failure part way leaves nothing behind.
     *
     * @param request the request body, already checked by Bean Validation
     * @return the stored transaction with its new SB reference
     * @throws BusinessRuleException when a business check fails
     */
    @Transactional
    public TransactionResponse process(TransactionRequest request) {
        ValidatedTransaction valid = validator.validate(request);
        String reference = REFERENCE_PREFIX + transactions.nextReferenceNumber();
        BankTransaction tx = new BankTransaction(reference, valid.account(), valid.transactionType(),
                valid.channel(), valid.location(), request.transactionDate(), request.amountZar());
        tx.recordOutcome(status(TransactionStatus.SUCCESS), riskLevel(RiskLevel.LOW));
        transactions.save(tx);
        log.debug("Stored transaction {} on account {}", reference, request.accountNumber());
        return TransactionResponse.from(tx);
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
        return TransactionResponse.from(tx);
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
