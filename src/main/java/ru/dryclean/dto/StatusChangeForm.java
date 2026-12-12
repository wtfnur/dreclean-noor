package ru.dryclean.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ru.dryclean.model.OrderStatus;

/**
 * Запрос на смену статуса заказа.
 */
public record StatusChangeForm(@NotNull(message = "Укажите новый статус") OrderStatus status,
                               @Size(max = 500, message = "Комментарий не длиннее 500 символов") String comment) {
}
