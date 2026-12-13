package za.co.mindworx.wm03.web;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.web.dto.ApiError;

/**
 * Turns exceptions into the {@link ApiError} body (mentor feedback M-01, US-16).
 *
 * @author MANDLA_JIANE
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private final Clock clock;

    /**
     * @param clock source of the error timestamp
     */
    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    /**
     * A business rule failed (US-03).
     *
     * @param ex the exception
     * @return 422 with the rule's error code
     */
    @ExceptionHandler(BusinessRuleException.class)
    public ResponseEntity<ApiError> unprocessable(BusinessRuleException ex) {
        return body(HttpStatus.UNPROCESSABLE_CONTENT, ex.getCode().name(), ex.getMessage(), List.of());
    }

    private ResponseEntity<ApiError> body(HttpStatus status, String code, String message,
            List<ApiError.FieldErrorDetail> fieldErrors) {
        ApiError error = new ApiError(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS), status.value(), code, message, fieldErrors);
        return ResponseEntity.status(status).body(error);
    }
}
