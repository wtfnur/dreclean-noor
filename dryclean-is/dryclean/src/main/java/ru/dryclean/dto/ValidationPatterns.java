package ru.dryclean.dto;

/**
 * Общие регулярные выражения для проверки входных данных.
 */
public final class ValidationPatterns {

    /** Телефон: необязательный «+» и 10–15 цифр. */
    public static final String PHONE = "^\\+?[0-9]{10,15}$";

    /** Сообщение об ошибке формата телефона. */
    public static final String PHONE_MESSAGE = "Телефон должен содержать 10–15 цифр, допускается + в начале";

    private ValidationPatterns() {
    }
}
