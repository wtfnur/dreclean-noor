package ru.dryclean.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

/**
 * Запрос на внесение оплаты по заказу.
 */
public record PaymentForm(@NotNull(message = "Укажите сумму")
                          @DecimalMin(value = "0.01", message = "Сумма должна быть больше нуля")
                          @Digits(integer = 8, fraction = 2) BigDecimal amount) {
}
