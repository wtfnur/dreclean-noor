package ru.dryclean.exception;

/**
 * Запись не найдена (HTTP 404).
 */
public class NotFoundException extends RuntimeException {

    /** Создаёт исключение с сообщением для пользователя. */
    public NotFoundException(String message) {
        super(message);
    }
}
