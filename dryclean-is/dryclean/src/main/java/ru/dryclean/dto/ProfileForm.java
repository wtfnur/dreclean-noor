package ru.dryclean.dto;

import jakarta.validation.constraints.*;

/**
 * Форма редактирования собственного профиля. Пустой пароль — не менять.
 */
public record ProfileForm(
        @NotBlank(message = "Укажите ФИО") @Size(max = 150) String fullName,
        @NotBlank(message = "Укажите телефон") @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @NotBlank(message = "Укажите email") @Email(message = "Некорректный email") @Size(max = 150) String email,
        @Size(max = 100) String password) {
}
