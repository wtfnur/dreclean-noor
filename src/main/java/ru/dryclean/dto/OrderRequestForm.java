package ru.dryclean.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDate;
import java.util.List;

/**
 * Онлайн-заявка клиента: услуги с количеством, филиал, дата сдачи вещей.
 */
public record OrderRequestForm(
        @NotNull(message = "Выберите филиал") Long branchId,
        @NotNull(message = "Укажите дату сдачи вещей") @FutureOrPresent(message = "Дата сдачи не может быть в прошлом") LocalDate dropOffDate,
        @Size(max = 1000) String comment,
        @NotEmpty(message = "Выберите хотя бы одну услугу") @Size(max = 30) List<@Valid Item> items) {

    /** Позиция заявки: услуга и количество. */
    public record Item(@NotNull(message = "Выберите услугу") Long serviceId,
                       @Min(value = 1, message = "Количество — не менее 1") @Max(100) int quantity) {
    }
}
