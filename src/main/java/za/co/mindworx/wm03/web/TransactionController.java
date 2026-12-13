package za.co.mindworx.wm03.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import za.co.mindworx.wm03.service.TransactionService;
import za.co.mindworx.wm03.web.dto.PageResponse;
import za.co.mindworx.wm03.web.dto.TransactionRequest;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * Transaction endpoints for channel systems and operations users.
 *
 * @author MANDLA_JIANE
 */
@RestController
@RequestMapping("/api/v1")
public class TransactionController {

    /**
     * Highest page number accepted (BUG-02). Page times size must stay below Integer.MAX_VALUE for
     * the database offset, and size is at most 100, so 1 000 000 is safe and far above any real
     * account history.
     */
    static final long MAX_PAGE = 1_000_000;

    private final TransactionService service;

    /**
     * Creates the transaction controller.
     *
     * @param service the transaction service
     */
    public TransactionController(TransactionService service) {
        this.service = service;
    }

    /**
     * Submits a new transaction (US-01).
     *
     * @param request the transaction
     * @return 201 with the stored transaction and a Location header pointing at it, 400 when a
     *         field is missing or badly formed, 422 when a business rule fails
     */
    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse created = service.process(request);
        return ResponseEntity.created(URI.create("/api/v1/transactions/" + created.reference())).body(created);
    }

    /**
     * Looks up one transaction (US-04).
     *
     * @param reference the SB reference, for example SB200000
     * @return the transaction, or 404 with TRANSACTION_NOT_FOUND
     */
    @GetMapping("/transactions/{reference}")
    public TransactionResponse getByReference(@PathVariable String reference) {
        return service.findByReference(reference);
    }

    /**
     * Lists the transactions of one account, newest first (US-05).
     *
     * @param accountNumber the 10 digit account number
     * @param page          page number, starting at 0
     * @param size          page size, default 20, values above 100 are capped at 100
     * @return one page of transactions, 404 with ACCOUNT_NOT_FOUND for an unknown account, 400 for
     *         a negative page, a page above 1 000 000 or a size below 1
     */
    @GetMapping("/accounts/{accountNumber}/transactions")
    public PageResponse<TransactionResponse> listForAccount(@PathVariable String accountNumber,
            @RequestParam(defaultValue = "0") @Min(0) @Max(MAX_PAGE) int page,
            @RequestParam(defaultValue = "20") @Min(1) int size) {
        return service.listForAccount(accountNumber, page, size);
    }
}
