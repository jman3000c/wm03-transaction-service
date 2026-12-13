package za.co.mindworx.wm03.web;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import za.co.mindworx.wm03.service.TransactionService;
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
     * @return 201 with the stored transaction and a Location header pointing at it
     */
    @PostMapping("/transactions")
    public ResponseEntity<TransactionResponse> create(@RequestBody TransactionRequest request) {
        TransactionResponse created = service.process(request);
        return ResponseEntity.created(URI.create("/api/v1/transactions/" + created.reference())).body(created);
    }
}
