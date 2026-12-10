package ru.dryclean.exception;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;
import ru.dryclean.dto.ErrorDto;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Глобальный обработчик ошибок REST API: возвращает JSON с понятным сообщением и HTTP-кодом.
 */
@RestControllerAdvice(basePackages = "ru.dryclean.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Ошибки валидации DTO (400) с сообщениями по полям. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fields = new LinkedHashMap<>();
        for (FieldError fe : ex.getBindingResult().getFieldErrors()) {
            fields.putIfAbsent(fe.getField(), fe.getDefaultMessage());
        }
        ex.getBindingResult().getGlobalErrors().forEach(ge -> fields.putIfAbsent(ge.getObjectName(), ge.getDefaultMessage()));
        String message = fields.isEmpty() ? "Проверьте введённые данные" : String.join("; ", fields.values());
        return ResponseEntity.badRequest()
                .body(new ErrorDto(400, "Bad Request", message, fields, LocalDateTime.now()));
    }

    /** Ошибки валидации параметров (400). */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorDto> handleConstraint(ConstraintViolationException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Некорректный JSON или параметр неверного типа (400). */
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<ErrorDto> handleBadInput(Exception ex) {
        return error(HttpStatus.BAD_REQUEST, "Некорректный формат данных запроса");
    }

    /** Нарушение бизнес-правила (400). */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorDto> handleBusiness(BusinessException ex) {
        return error(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    /** Неверный логин или пароль (401). */
    @ExceptionHandler({BadCredentialsException.class, DisabledException.class})
    public ResponseEntity<ErrorDto> handleBadCredentials(Exception ex) {
        String msg = ex instanceof DisabledException ? "Учётная запись заблокирована" : "Неверный email или пароль";
        return error(HttpStatus.UNAUTHORIZED, msg);
    }

    /** Нет прав доступа (403). */
    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorDto> handleAccessDenied(AccessDeniedException ex) {
        return error(HttpStatus.FORBIDDEN, "Недостаточно прав для выполнения операции");
    }

    /** Запись не найдена (404). */
    @ExceptionHandler({NotFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorDto> handleNotFound(Exception ex) {
        String msg = ex instanceof NotFoundException ? ex.getMessage() : "Ресурс не найден";
        return error(HttpStatus.NOT_FOUND, msg);
    }

    /** Конфликт данных (409). */
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<ErrorDto> handleConflict(ConflictException ex) {
        return error(HttpStatus.CONFLICT, ex.getMessage());
    }

    /** Нарушение ограничений БД (409). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorDto> handleIntegrity(DataIntegrityViolationException ex) {
        log.warn("Нарушение целостности данных: {}", ex.getMostSpecificCause().getMessage());
        return error(HttpStatus.CONFLICT, "Операция нарушает целостность данных (запись используется или дублируется)");
    }

    /** Непредвиденная ошибка (500): подробности только в журнале. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> handleOther(Exception ex) {
        log.error("Непредвиденная ошибка", ex);
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "Внутренняя ошибка сервера. Попробуйте позже.");
    }

    private ResponseEntity<ErrorDto> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(ErrorDto.of(status.value(), status.getReasonPhrase(), message));
    }
}
