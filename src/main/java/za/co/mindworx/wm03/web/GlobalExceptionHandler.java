package za.co.mindworx.wm03.web;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;

import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.service.ErrorCode;
import za.co.mindworx.wm03.service.NotFoundException;
import za.co.mindworx.wm03.web.dto.ApiError;

/**
 * Turns exceptions into the {@link ApiError} body (mentor feedback M-01, US-16).
 *
 * @author MANDLA_JIANE
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Comparator<ApiError.FieldErrorDetail> FIELD_ORDER =
            Comparator.comparing(ApiError.FieldErrorDetail::field).thenComparing(ApiError.FieldErrorDetail::message);

    private final Clock clock;

    /**
     * @param clock source of the error timestamp
     */
    public GlobalExceptionHandler(Clock clock) {
        this.clock = clock;
    }

    /**
     * One or more fields in the request body failed Bean Validation (US-02). Every failed field is
     * listed, sorted by name so the order is the same on every call.
     *
     * @param ex the exception
     * @return 400 with code VALIDATION_FAILED
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException ex) {
        List<ApiError.FieldErrorDetail> fields = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> new ApiError.FieldErrorDetail(error.getField(), error.getDefaultMessage()))
                .sorted(FIELD_ORDER)
                .toList();
        return validationFailed(fields);
    }

    /**
     * A query or path parameter failed its constraint, for example {@code size=0} (US-05).
     *
     * @param ex the exception
     * @return 400 with code VALIDATION_FAILED and one entry per failed parameter
     */
    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ApiError> invalidParameter(HandlerMethodValidationException ex) {
        List<ApiError.FieldErrorDetail> fields = ex.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> new ApiError.FieldErrorDetail(
                                result.getMethodParameter().getParameterName(), error.getDefaultMessage())))
                .sorted(FIELD_ORDER)
                .toList();
        return validationFailed(fields);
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

    /**
     * The resource in the URL does not exist (US-04, US-05).
     *
     * @param ex the exception
     * @return 404 with the resource's error code
     */
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiError> notFound(NotFoundException ex) {
        return body(HttpStatus.NOT_FOUND, ex.getCode().name(), ex.getMessage(), List.of());
    }

    private ResponseEntity<ApiError> validationFailed(List<ApiError.FieldErrorDetail> fields) {
        String message = fields.size() == 1 ? "1 field is invalid" : fields.size() + " fields are invalid";
        return body(HttpStatus.BAD_REQUEST, ErrorCode.VALIDATION_FAILED.name(), message, fields);
    }

    private ResponseEntity<ApiError> body(HttpStatus status, String code, String message,
            List<ApiError.FieldErrorDetail> fieldErrors) {
        ApiError error = new ApiError(OffsetDateTime.now(clock).truncatedTo(ChronoUnit.MILLIS), status.value(), code, message, fieldErrors);
        return ResponseEntity.status(status).body(error);
    }
}
