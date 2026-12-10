package ru.dryclean.dto;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Единый формат ошибки API.
 */
public record ErrorDto(int status, String error, String message, Map<String, String> fields,
                       LocalDateTime timestamp) {

    /** Создаёт ошибку без ошибок полей. */
    public static ErrorDto of(int status, String error, String message) {
        return new ErrorDto(status, error, message, Map.of(), LocalDateTime.now());
    }
}
