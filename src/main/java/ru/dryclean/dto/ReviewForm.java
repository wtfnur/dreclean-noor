package ru.dryclean.dto;

import jakarta.validation.constraints.*;

/**
 * Форма отзыва клиента.
 */
public record ReviewForm(
        @Min(value = 1, message = "Оценка от 1 до 5") @Max(value = 5, message = "Оценка от 1 до 5") int rating,
        @NotBlank(message = "Напишите текст отзыва") @Size(max = 1000, message = "Отзыв не длиннее 1000 символов") String text) {
}
