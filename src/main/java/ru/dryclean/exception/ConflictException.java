package ru.dryclean.exception;

/**
 * Конфликт данных: дубликат или запись используется другими (HTTP 409).
 */
public class ConflictException extends RuntimeException {

    /** Создаёт исключение с сообщением для пользователя. */
    public ConflictException(String message) {
        super(message);
    }
}
