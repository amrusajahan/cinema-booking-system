package com.example.cinema.common;

import com.example.cinema.booking.InvalidBookingException;
import com.example.cinema.booking.SeatUnavailableException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> handleNotFound(ResourceNotFoundException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.NOT_FOUND, "NOT_FOUND", ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(InvalidBookingException.class)
    public ResponseEntity<ApiError> handleInvalidBooking(InvalidBookingException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "INVALID_BOOKING", ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(SeatUnavailableException.class)
    public ResponseEntity<ApiError> handleSeatUnavailable(SeatUnavailableException ex, HttpServletRequest req) {
        ApiError body = ApiError.of(HttpStatus.CONFLICT, "SEAT_UNAVAILABLE",
                        "Some of the selected seats were just booked by someone else.", req.getRequestURI())
                .withSeatIds(ex.getSeatIds());   // lets the UI highlight exactly which seats were lost
        return respond(body);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> fields.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        ApiError body = ApiError.of(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED",
                        "Please correct the highlighted fields.", req.getRequestURI())
                .withFieldErrors(fields);
        return respond(body);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiError> handleUnreadableBody(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Request body is missing or is not valid JSON.", req.getRequestURI()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "MALFORMED_REQUEST",
                "Invalid value for '" + ex.getName() + "'.", req.getRequestURI()));
    }

    /** Safety net: anything we didn't anticipate. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleOther(Exception ex, HttpServletRequest req) {
        // Spring's own web exceptions (unknown URL -> 404, wrong verb -> 405, ...) carry a proper
        // status already. Without this branch the catch-all would wrongly turn them into 500s.
        if (ex instanceof org.springframework.web.ErrorResponse framework) {
            HttpStatus status = HttpStatus.valueOf(framework.getStatusCode().value());
            String detail = framework.getBody().getDetail();
            return respond(ApiError.of(status, "REQUEST_ERROR",
                    detail != null ? detail : status.getReasonPhrase(), req.getRequestURI()));
        }
        log.error("Unexpected error on {}", req.getRequestURI(), ex);   // full stack trace in OUR logs
        return respond(ApiError.of(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "Something went wrong. Please try again.", req.getRequestURI()));   // generic to the client
    }

    private ResponseEntity<ApiError> respond(ApiError body) {
        return ResponseEntity.status(body.status()).body(body);
    }

    // Thrown by AuthenticationManager during login (bad password, unknown user, disabled account).
    // One generic message for all of them, so attackers can't discover which usernames exist.
    @ExceptionHandler(org.springframework.security.core.AuthenticationException.class)
    public ResponseEntity<ApiError> handleAuthentication(
            org.springframework.security.core.AuthenticationException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                "Invalid username or password.", req.getRequestURI()));
    }

    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ApiError> handleConflict(ConflictException ex, HttpServletRequest req) {
        // Unlike SEAT_UNAVAILABLE, these messages are written for humans, so we pass them through.
        return respond(ApiError.of(HttpStatus.CONFLICT, ex.getCode(), ex.getMessage(), req.getRequestURI()));
    }

    @ExceptionHandler(BadRequestException.class)
    public ResponseEntity<ApiError> handleBadRequest(BadRequestException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.BAD_REQUEST, "BAD_REQUEST", ex.getMessage(), req.getRequestURI()));
    }

    // Safety net: a database constraint fired that the service didn't pre-check
    // (e.g. two admins racing). Never echo the SQL error to the client.
    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<ApiError> handleIntegrity(
            org.springframework.dao.DataIntegrityViolationException ex, HttpServletRequest req) {
        log.warn("Data integrity violation on {}", req.getRequestURI(), ex);
        return respond(ApiError.of(HttpStatus.CONFLICT, "DATA_CONFLICT",
                "This change conflicts with existing data. Refresh and try again.", req.getRequestURI()));
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiError> handleTooLarge(
            org.springframework.web.multipart.MaxUploadSizeExceededException ex, HttpServletRequest req) {
        return respond(ApiError.of(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                "That file is too large. Please choose a smaller image.", req.getRequestURI()));
    }
}