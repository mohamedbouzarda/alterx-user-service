package org.dxc.userservice.shared.adapter.in.web.advisor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import org.dxc.userservice.shared.adapter.in.web.filters.MdcCorrelationIdFilter;
import org.dxc.userservice.shared.application.exceptions.AbstractApplicationException;
import org.dxc.userservice.shared.domain.exceptions.AbstractDomainException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.List;

/**
 * Global exception handler for the User Service REST layer.
 *
 * <p>Intercepts all exceptions thrown by controllers and handlers, and maps
 * them to a consistent {@link ErrorResponse} JSON body. No controller or
 * handler should ever return an error response directly.
 *
 * <h3>Exception hierarchy and HTTP mapping</h3>
 * <ul>
 *   <li>{@link AbstractApplicationException} → dynamic status from {@code getHttpStatus()}
 *       (404, 409, 403, etc.)</li>
 *   <li>{@link AbstractDomainException} → 422 Unprocessable Entity (broken business invariant)</li>
 *   <li>{@link MethodArgumentNotValidException} → 400 Bad Request (Bean Validation failure
 *       on {@code @RequestBody})</li>
 *   <li>{@link ConstraintViolationException} → 400 Bad Request (Bean Validation failure
 *       on {@code @RequestParam} / {@code @PathVariable})</li>
 *   <li>{@link AccessDeniedException} → 403 Forbidden (Spring Security method security)</li>
 *   <li>{@link Exception} → 500 Internal Server Error (unexpected errors — always logged)</li>
 * </ul>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    // ── Application exceptions (404, 409, 403, …) ────────────────────────────

    @ExceptionHandler(AbstractApplicationException.class)
    public ResponseEntity<ErrorResponse> handleApplicationException(AbstractApplicationException ex) {
        log.warn("Application exception: {}", ex.getMessage());
        return ResponseEntity
                .status(ex.getHttpStatus())
                .body(ErrorResponse.of(ex.getHttpStatus(), ex.getMessage()));
    }

    // ── Domain exceptions (422 — broken business invariant) ──────────────────

    @ExceptionHandler(AbstractDomainException.class)
    public ResponseEntity<ErrorResponse> handleDomainException(AbstractDomainException ex) {
        log.warn("Domain invariant violated: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(ErrorResponse.of(422, ex.getMessage()));
    }

    // ── Malformed request body (e.g. unknown enum, bad JSON) ─────────────────

    /**
     * Handles {@link HttpMessageNotReadableException} thrown by Jackson when
     * the request body cannot be deserialized — for example, an unknown enum
     * constant or a completely malformed JSON payload.
     *
     * <p>Without this handler the catch-all {@link Exception} clause would
     * return a misleading 500. The real cause is always a client error → 400.
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMessageNotReadable(HttpMessageNotReadableException ex) {
        log.warn("Unreadable request body: {}", ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Malformed or unreadable request body."));
    }

    // ── Type mismatch — invalid enum in @PathVariable / @RequestParam ─────────

    /**
     * Handles {@link MethodArgumentTypeMismatchException} thrown by Spring MVC
     * when a {@code @PathVariable} or {@code @RequestParam} cannot be converted
     * to its target type — for example, an unknown enum constant in the URL path.
     *
     * <p>Without this handler the catch-all {@link Exception} clause would
     * return a misleading 500. The real cause is always a client error → 400.
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = String.format("Invalid value '%s' for parameter '%s'.",
                ex.getValue(), ex.getName());
        log.warn("Type mismatch: {}", message);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, message));
    }

    // ── Bean Validation — @RequestBody (@Valid) ───────────────────────────────

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex) {
        List<String> errors = ex.getBindingResult()
                .getFieldErrors()
                .stream()
                .map(fe -> fe.getField() + ": " + fe.getDefaultMessage())
                .toList();

        log.warn("Validation failed: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Validation failed", errors));
    }

    // ── Bean Validation — @RequestParam / @PathVariable ──────────────────────

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(ConstraintViolationException ex) {
        List<String> errors = ex.getConstraintViolations()
                .stream()
                .map(cv -> cv.getPropertyPath() + ": " + cv.getMessage())
                .toList();

        log.warn("Constraint violation: {}", errors);
        return ResponseEntity
                .status(HttpStatus.BAD_REQUEST)
                .body(ErrorResponse.of(400, "Constraint violation", errors));
    }

    // ── Spring Security — method-level @RolesAllowed ──────────────────────────

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(AccessDeniedException ex, HttpServletRequest request) {
        log.warn("Access denied (403): {} {} — principal=[{}] — {}",
                request.getMethod(), request.getRequestURI(), principalName(), ex.getMessage());
        return ResponseEntity
                .status(HttpStatus.FORBIDDEN)
                .body(ErrorResponse.of(403, "Access denied."));
    }

    private static String principalName() {
        var authentication = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return authentication != null ? authentication.getName() : "anonymous";
    }

    // ── Catch-all — unexpected errors ─────────────────────────────────────────

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        // Always log the full stack trace for unexpected errors
        log.error("Unexpected error", ex);
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(ErrorResponse.of(500, "An unexpected error occurred. Please try again later."));
    }

    // ── Error response body ───────────────────────────────────────────────────

    /**
     * Uniform error response body returned for all error scenarios.
     *
     * <p>The {@code errors} field is included only when there are field-level
     * validation failures; it is omitted (null) for single-message errors.
     *
     * @param status        HTTP status code
     * @param message       human-readable summary of the error
     * @param errors        optional list of field-level validation errors
     * @param timestamp     UTC instant when the error occurred
     * @param correlationId request correlation identifier, when available
     *                      (see {@link MdcCorrelationIdFilter})
     */
    public record ErrorResponse(
            int status,
            String message,
            List<String> errors,
            Instant timestamp,
            String correlationId
    ) {
        static ErrorResponse of(int status, String message) {
            return new ErrorResponse(status, message, null, Instant.now(), currentCorrelationId());
        }

        static ErrorResponse of(int status, String message, List<String> errors) {
            return new ErrorResponse(status, message, errors, Instant.now(), currentCorrelationId());
        }

        private static String currentCorrelationId() {
            return MDC.get(MdcCorrelationIdFilter.CORRELATION_ID_MDC_KEY);
        }
    }
}