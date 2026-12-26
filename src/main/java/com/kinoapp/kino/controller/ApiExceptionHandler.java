package com.kinoapp.kino.controller;

import com.kinoapp.kino.dto.ErrorResponse;
import com.kinoapp.kino.service.Messages;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

// JSON errors for the @RestController API only; the HTML pages keep GlobalExceptionHandler.
// No catch-all on purpose: Spring answers its own request errors (415, 405...) and Boot answers real crashes with a JSON 500
// (Boot logs those at ERROR with the stack trace, so they land in kino-error.log).
@Slf4j
@RestControllerAdvice(annotations = RestController.class)
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiExceptionHandler {

    private final Messages messages;

    public ApiExceptionHandler(Messages messages) {
        this.messages = messages;
    }

    // Missing movie/screening/booking (thrown by the services)
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> handleStatus(ResponseStatusException ex, HttpServletRequest req) {
        return body(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), req, null);
    }

    // Bean validation failed on @RequestBody
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        Map<String, String> fields = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors().forEach(f -> fields.putIfAbsent(f.getField(), f.getDefaultMessage()));
        return body(HttpStatus.BAD_REQUEST, messages.get("error.validation"), req, fields);
    }

    // Broken JSON, wrong types, bad date format
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, messages.get("error.json"), req, null);
    }

    // e.g. /api/movies/abc
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException ex, HttpServletRequest req) {
        return body(HttpStatus.BAD_REQUEST, messages.get("error.param", ex.getName()), req, null);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ErrorResponse> handleBadInput(IllegalArgumentException ex, HttpServletRequest req) {
        // Library bugs throw this type too, so keep the trace (visible at DEBUG)
        log.debug("Bad input", ex);
        return body(HttpStatus.BAD_REQUEST, ex.getMessage(), req, null);
    }

    // Business rule broken: no seats left, hall taken, movie has bookings
    @ExceptionHandler({IllegalStateException.class, DataIntegrityViolationException.class})
    public ResponseEntity<ErrorResponse> handleConflict(Exception ex, HttpServletRequest req) {
        log.debug("Conflict", ex);
        String msg = ex instanceof IllegalStateException ? ex.getMessage() : messages.get("error.conflict");
        return body(HttpStatus.CONFLICT, msg, req, null);
    }

    private ResponseEntity<ErrorResponse> body(HttpStatus status, String message, HttpServletRequest req,
                                               Map<String, String> fields) {
        // One line per rejected request; no stack trace and no request data
        log.warn("{} {} -> {} {}", req.getMethod(), req.getRequestURI(), status.value(), message);
        return ResponseEntity.status(status).body(new ErrorResponse(
                LocalDateTime.now(), status.value(), messages.status(status), message, req.getRequestURI(), fields));
    }
}
