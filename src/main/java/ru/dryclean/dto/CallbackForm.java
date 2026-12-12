package ru.dryclean.dto;

import jakarta.validation.constraints.*;

/**
 * Форма заявки на обратный звонок.
 */
public record CallbackForm(
        @NotBlank(message = "Укажите имя") @Size(max = 100) String name,
        @NotBlank(message = "Укажите телефон") @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone,
        @Size(max = 500, message = "Комментарий не длиннее 500 символов") String comment,
        @AssertTrue(message = "Необходимо согласие на обработку персональных данных") boolean consent) {
}
