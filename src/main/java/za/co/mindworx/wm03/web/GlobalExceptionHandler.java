package za.co.mindworx.wm03.web;

import java.time.Clock;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.List;

import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import tools.jackson.core.JacksonException;

import za.co.mindworx.wm03.service.BusinessRuleException;
import za.co.mindworx.wm03.service.ErrorCode;
import za.co.mindworx.wm03.service.NotFoundException;
import za.co.mindworx.wm03.web.dto.ApiError;

/**
 * Turns exceptions into the {@link ApiError} body (mentor feedback M-01, US-16).
 *
 * <p>Every error leaves the API in the same shape. Messages are written here or come from the
 * service exceptions, never from framework or JDBC exceptions, so no class names, SQL or stack
 * traces reach a client. Unexpected failures are logged in full and returned as a plain 500.</p>
 *
 * @author MANDLA_JIANE
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private static final Comparator<ApiError.FieldErrorDetail> FIELD_ORDER =
            Comparator.comparing(ApiError.FieldErrorDetail::field).thenComparing(ApiError.FieldErrorDetail::message);

    private final Clock clock;

    /**
     * Creates the global exception handler.
     *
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

    /**
     * The body is missing, is not JSON or has a value of the wrong type, for example
     * {@code "amountZar": "abc"} or a date that cannot be read (US-16). When Jackson knows which
     * field failed it is named, the Jackson message itself is not returned.
     *
     * @param ex the exception
     * @return 400 with VALIDATION_FAILED and the field, or MALFORMED_REQUEST when no field is known
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> unreadableBody(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JacksonException jackson && !jackson.getPath().isEmpty()) {
            String field = jackson.getPath().stream()
                    .map(ref -> ref.getPropertyName() != null ? ref.getPropertyName() : "[" + ref.getIndex() + "]")
                    .collect(Collectors.joining("."));
            return validationFailed(List.of(new ApiError.FieldErrorDetail(field, "has a value of the wrong type or format")));
        }
        return body(HttpStatus.BAD_REQUEST, ErrorCode.MALFORMED_REQUEST.name(),
                "Request body is missing or is not valid JSON", List.of());
    }

    /**
     * A path or query value cannot be converted, for example {@code status=bogus} on the alert queue
     * or a text alert id (US-16).
     *
     * @param ex the exception
     * @return 400 with VALIDATION_FAILED naming the parameter
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> typeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = "has an invalid value";
        if (ex.getRequiredType() != null && ex.getRequiredType().isEnum()) {
            message = "must be one of " + List.of(ex.getRequiredType().getEnumConstants());
        }
        return validationFailed(List.of(new ApiError.FieldErrorDetail(ex.getName(), message)));
    }

    /**
     * No endpoint has the URL (US-16).
     *
     * @param ex the exception
     * @return 404 with NOT_FOUND
     */
    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ApiError> noEndpoint(NoResourceFoundException ex) {
        return body(HttpStatus.NOT_FOUND, ErrorCode.NOT_FOUND.name(), "No endpoint /" + ex.getResourcePath(), List.of());
    }

    /**
     * The URL exists but not for this HTTP method, for example DELETE on a transaction (US-16).
     *
     * @param ex the exception
     * @return 405 with METHOD_NOT_ALLOWED
     */
    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiError> methodNotAllowed(HttpRequestMethodNotSupportedException ex) {
        return body(HttpStatus.METHOD_NOT_ALLOWED, ErrorCode.METHOD_NOT_ALLOWED.name(),
                ex.getMethod() + " is not supported on this URL", List.of());
    }

    /**
     * The body was not sent as JSON (US-16).
     *
     * @param ex the exception
     * @return 415 with UNSUPPORTED_MEDIA_TYPE
     */
    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiError> unsupportedMediaType(HttpMediaTypeNotSupportedException ex) {
        return body(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ErrorCode.UNSUPPORTED_MEDIA_TYPE.name(),
                "Send the body as application/json", List.of());
    }

    /**
     * Anything else. The full exception is logged for support, the client gets a fixed message
     * (US-16).
     *
     * @param ex the exception
     * @return 500 with INTERNAL_ERROR
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> unexpected(Exception ex) {
        log.error("Unexpected error", ex);
        return body(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCode.INTERNAL_ERROR.name(),
                "An unexpected error occurred", List.of());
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
