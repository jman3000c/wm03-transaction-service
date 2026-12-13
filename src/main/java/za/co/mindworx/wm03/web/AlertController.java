package za.co.mindworx.wm03.web;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

import za.co.mindworx.wm03.domain.AlertStatus;
import za.co.mindworx.wm03.service.AlertService;
import za.co.mindworx.wm03.web.dto.AlertResponse;
import za.co.mindworx.wm03.web.dto.AssignRequest;
import za.co.mindworx.wm03.web.dto.CloseRequest;

/**
 * Fraud alert endpoints for the Fraud Monitoring Team (EP-03).
 *
 * @author MANDLA_JIANE
 */
@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService service;

    /**
     * Creates the alert controller.
     *
     * @param service the alert service
     */
    public AlertController(AlertService service) {
        this.service = service;
    }

    /**
     * The alert queue, oldest first, at most 100 (US-12).
     *
     * @param status OPEN (the default), INVESTIGATING, CLOSED_FRAUD or CLOSED_FALSE_POSITIVE
     * @return the alerts
     */
    @GetMapping
    public List<AlertResponse> list(@RequestParam(defaultValue = "OPEN") AlertStatus status) {
        return service.listByStatus(status);
    }

    /**
     * Assigns an alert to a fraud analyst (US-13).
     *
     * @param id      the alert id
     * @param request the analyst's username
     * @return the updated alert, 404 for an unknown alert or user, 422 for a user who is not a
     *         fraud analyst or a closed alert
     */
    @PatchMapping("/{id}/assign")
    public AlertResponse assign(@PathVariable long id, @Valid @RequestBody AssignRequest request) {
        return service.assign(id, request.username());
    }

    /**
     * Closes an alert as fraud or false positive (US-14).
     *
     * @param id      the alert id
     * @param request the outcome
     * @return the updated alert, 404 for an unknown alert, 422 when it is already closed
     */
    @PatchMapping("/{id}/close")
    public AlertResponse close(@PathVariable long id, @Valid @RequestBody CloseRequest request) {
        return service.close(id, request.outcome());
    }
}
