package ru.university.warehouse.exception;

import java.time.LocalDateTime;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDetails> handleApiException(ApiException ex, WebRequest request) {
        return error(ex.getStatus(), ex.getMessage(), request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDetails> handleAuthentication(WebRequest request) {
        return error(HttpStatus.UNAUTHORIZED, "Неверные учётные данные", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDetails> handleConflict(WebRequest request) {
        return error(HttpStatus.CONFLICT, "Операция нарушает ограничение базы данных", request);
    }

    private ResponseEntity<ErrorDetails> error(HttpStatus status, String message, WebRequest request) {
        return ResponseEntity.status(status).body(new ErrorDetails(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, request.getDescription(false)));
    }
}
