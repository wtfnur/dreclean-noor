package ru.dryclean.dto;

import ru.dryclean.model.OrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Результат отслеживания заказа (минимум данных для гостя).
 */
public record TrackDto(String orderNumber, OrderStatus status, LocalDateTime createdAt, LocalDate readyDate) {
}
