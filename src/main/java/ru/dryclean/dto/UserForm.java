package ru.dryclean.dto;

import jakarta.validation.constraints.*;
import ru.dryclean.model.Role;

/**
 * Форма создания/редактирования пользователя (админ) или клиента (приёмщик).
 * Пароль обязателен только при создании.
 */
public record UserForm(
        @NotBlank(message = "Укажите ФИО") @Size(max = 150) String fullName,
        @NotBlank(message = "Укажите телефон") @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @NotBlank(message = "Укажите email") @Email(message = "Некорректный email") @Size(max = 150) String email,
        @Size(min = 8, max = 100, message = "Пароль должен быть не короче 8 символов") String password,
        Role role,
        Boolean enabled) {
}
