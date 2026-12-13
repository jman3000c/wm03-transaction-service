package za.co.mindworx.wm03.web.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Body of {@code PATCH /api/v1/alerts/{id}/close} (US-14).
 *
 * @param outcome CLOSED_FRAUD or CLOSED_FALSE_POSITIVE
 * @author MANDLA_JIANE
 */
public record CloseRequest(
        @NotBlank
        @Pattern(regexp = "CLOSED_FRAUD|CLOSED_FALSE_POSITIVE", message = "must be CLOSED_FRAUD or CLOSED_FALSE_POSITIVE")
        String outcome) {
}
