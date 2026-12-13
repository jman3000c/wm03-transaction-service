package za.co.mindworx.wm03.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import za.co.mindworx.wm03.service.TransactionService;
import za.co.mindworx.wm03.web.dto.TransactionRequest;
import za.co.mindworx.wm03.web.dto.TransactionResponse;

/**
 * Transaction endpoints for channel systems and operations users.
 *
 * @author MANDLA_JIANE
 */
@RestController
@Validated
@RequestMapping("/api/v1")
public class TransactionController {

    private final TransactionService service;

    /**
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
}
