package ru.dryclean.exception;

/**
 * Нарушение бизнес-правила, например недопустимый переход статуса (HTTP 400).
 */
public class BusinessException extends RuntimeException {

    /** Создаёт исключение с сообщением для пользователя. */
    public BusinessException(String message) {
        super(message);
    }
}
