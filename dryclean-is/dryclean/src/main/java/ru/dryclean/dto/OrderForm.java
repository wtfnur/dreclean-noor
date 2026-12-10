package ru.dryclean.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

/**
 * Форма создания/редактирования заказа приёмщиком.
 */
public record OrderForm(
        @NotNull(message = "Выберите клиента") Long clientId,
        @NotNull(message = "Выберите филиал") Long branchId,
        boolean urgent,
        @Min(value = 0, message = "Скидка от 0 до 50%") @Max(value = 50, message = "Скидка от 0 до 50%") int discountPercent,
        @Size(max = 1000) String comment,
        @NotEmpty(message = "Добавьте хотя бы одну позицию") @Size(max = 50) List<@Valid Item> items) {

    /** Позиция заказа: вещь, ткань, цвет, дефекты, услуга, количество. */
    public record Item(@NotNull(message = "Выберите услугу") Long serviceId,
                       @NotBlank(message = "Укажите вид изделия") @Size(max = 100) String garmentType,
                       Long fabricId,
                       @Size(max = 50) String colour,
                       @Size(max = 500) String defects,
                       @Min(value = 1, message = "Количество — не менее 1") @Max(100) int quantity) {
    }
}
