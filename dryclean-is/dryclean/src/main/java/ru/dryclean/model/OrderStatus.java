package ru.dryclean.model;

/**
 * Статусы жизненного цикла заказа.
 */
public enum OrderStatus {
    /** Онлайн-заявка от клиента. */
    REQUESTED,
    /** Вещи приняты в филиале. */
    ACCEPTED,
    /** Заказ в работе у мастера. */
    IN_PROGRESS,
    /** Заказ готов к выдаче. */
    READY,
    /** Заказ выдан клиенту. */
    DELIVERED,
    /** Заказ отменён. */
    CANCELLED,
    /** Вещь повреждена при обработке. */
    DAMAGED
}
