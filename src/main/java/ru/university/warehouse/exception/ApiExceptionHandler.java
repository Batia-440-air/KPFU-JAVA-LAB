package ru.university.warehouse.exception;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import lombok.extern.slf4j.Slf4j;

@RestControllerAdvice
@Slf4j
public class ApiExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDetails> handleApiException(ApiException ex, WebRequest request) {
        return error(ex.getStatus(), ex.getMessage(), request);
    }

    // Ошибки валидации (@Valid): 400 и список полей с сообщениями
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDetails> validationExceptionHandler(MethodArgumentNotValidException ex,
            WebRequest request) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(fieldError -> fieldError.getField() + ": " + fieldError.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorDetails> handleAuthentication(WebRequest request) {
        return error(HttpStatus.UNAUTHORIZED, "Неверные учётные данные", request);
    }

    // Нет прав на операцию: 403
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDetails> accessDeniedExceptionHandler(AccessDeniedException ex, WebRequest request) {
        return error(HttpStatus.FORBIDDEN, ex.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDetails> handleConflict(WebRequest request) {
        return error(HttpStatus.CONFLICT, "Операция нарушает ограничение базы данных", request);
    }

    // Клиент закрыл соединение (например, вкладку с потоком отчётов SSE):
    // отвечать уже некому, поэтому ничего не пишем.
    @ExceptionHandler(AsyncRequestNotUsableException.class)
    public void clientDisconnected() {
    }

    // Все остальные ошибки: 500. Если у исключения есть свой HTTP-статус
    // (например, ResponseStatusException со статусом 400), используется он.
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDetails> globalExceptionHandler(Exception ex, WebRequest request) {
        HttpStatus status = ex instanceof ErrorResponse errorResponse
                ? HttpStatus.valueOf(errorResponse.getStatusCode().value())
                : HttpStatus.INTERNAL_SERVER_ERROR;
        String message = ex instanceof ErrorResponse errorResponse && errorResponse.getBody().getDetail() != null
                ? errorResponse.getBody().getDetail()
                : ex.getMessage();
        if (status.is5xxServerError()) {
            log.error("Ошибка обработки {}", request.getDescription(false), ex);
            message = "Внутренняя ошибка сервера";
        }
        return error(status, message, request);
    }

    private ResponseEntity<ErrorDetails> error(HttpStatus status, String message, WebRequest request) {
        return ResponseEntity.status(status).body(new ErrorDetails(LocalDateTime.now(), status.value(),
                status.getReasonPhrase(), message, request.getDescription(false)));
    }
}
