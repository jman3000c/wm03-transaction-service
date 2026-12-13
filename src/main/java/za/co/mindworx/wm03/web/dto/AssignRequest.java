package za.co.mindworx.wm03.web.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code PATCH /api/v1/alerts/{id}/assign} (US-13). WM03 has no login (WA0101 Q-09), so
 * the analyst is named in the body.
 *
 * @param username the analyst's {@code app_user.username}
 * @author MANDLA_JIANE
 */
public record AssignRequest(@NotBlank String username) {
}
