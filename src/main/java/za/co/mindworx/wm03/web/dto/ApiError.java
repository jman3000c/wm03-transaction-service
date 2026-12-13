package za.co.mindworx.wm03.web.dto;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * The one error body used by every endpoint (US-16). It never contains exception class names or
 * stack traces.
 *
 * @param timestamp   when the error happened
 * @param status      the HTTP status code, repeated for clients that only keep the body
 * @param code        a machine readable code, see {@code ErrorCode}
 * @param message     a short explanation for a person
 * @param fieldErrors every field that failed validation, empty for other errors
 * @author MANDLA_JIANE
 */
public record ApiError(OffsetDateTime timestamp, int status, String code, String message,
        List<FieldErrorDetail> fieldErrors) {

    /**
     * One failed field.
     *
     * @param field   the JSON field or query parameter name
     * @param message what is wrong with it
     */
    public record FieldErrorDetail(String field, String message) {
    }
}
