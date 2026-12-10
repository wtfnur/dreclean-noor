package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Данные формы входа.
 */
public record LoginRequest(
        @NotBlank(message = "Укажите email") String email,
        @NotBlank(message = "Укажите пароль") String password) {
}
