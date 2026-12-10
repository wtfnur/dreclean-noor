package ru.dryclean.dto;

import jakarta.validation.constraints.*;

/**
 * Данные формы регистрации клиента.
 */
public record RegisterRequest(
        @NotBlank(message = "Укажите ФИО") @Size(max = 150, message = "ФИО не длиннее 150 символов") String fullName,
        @NotBlank(message = "Укажите телефон") @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @NotBlank(message = "Укажите email") @Email(message = "Некорректный email") @Size(max = 150) String email,
        @NotBlank(message = "Укажите пароль") @Size(min = 8, max = 100, message = "Пароль должен быть не короче 8 символов") String password,
        @AssertTrue(message = "Необходимо согласие на обработку персональных данных") boolean consent) {
}
