package ru.dryclean.dto;

import ru.dryclean.model.Order;
import ru.dryclean.model.OrderItem;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.model.OrderStatusHistory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Полные данные заказа для ответа API, включая позиции и историю статусов.
 */
public record OrderDto(Long id, String orderNumber, Long clientId, String clientName, String clientPhone,
                       String receptionistName, Long branchId, String branchAddress, OrderStatus status,
                       boolean urgent, int discountPercent, BigDecimal totalAmount, BigDecimal paidAmount,
                       LocalDateTime createdAt, LocalDate dropOffDate, LocalDate readyDate,
                       LocalDateTime deliveredAt, String comment, List<Item> items, List<History> history) {

    /** Позиция заказа. */
    public record Item(Long id, Long serviceId, String serviceName, String garmentType, Long fabricId,
                       String fabricName, String colour, String defects, int quantity, BigDecimal price) {

        /** Преобразует позицию заказа в DTO. */
        static Item from(OrderItem i) {
            return new Item(i.getId(), i.getService().getId(), i.getService().getName(), i.getGarmentType(),
                    i.getFabric() == null ? null : i.getFabric().getId(),
                    i.getFabric() == null ? null : i.getFabric().getName(),
                    i.getColour(), i.getDefects(), i.getQuantity(), i.getPrice());
        }
    }

    /** Запись истории статусов. */
    public record History(OrderStatus status, String changedBy, LocalDateTime changedAt, String comment) {

        /** Преобразует запись истории в DTO. */
        static History from(OrderStatusHistory h) {
            return new History(h.getStatus(), h.getChangedBy() == null ? null : h.getChangedBy().getFullName(),
                    h.getChangedAt(), h.getComment());
        }
    }

    /** Полное преобразование заказа (с позициями и историей). */
    public static OrderDto from(Order o) {
        return build(o, o.getItems().stream().map(Item::from).toList(),
                o.getHistory().stream().map(History::from).toList());
    }

    /** Краткое преобразование заказа для таблиц (без позиций и истории). */
    public static OrderDto brief(Order o) {
        return build(o, List.of(), List.of());
    }

    private static OrderDto build(Order o, List<Item> items, List<History> history) {
        return new OrderDto(o.getId(), o.getOrderNumber(), o.getClient().getId(), o.getClient().getFullName(),
                o.getClient().getPhone(), o.getReceptionist() == null ? null : o.getReceptionist().getFullName(),
                o.getBranch().getId(), o.getBranch().getAddress(), o.getStatus(), o.isUrgent(),
                o.getDiscountPercent(), o.getTotalAmount(), o.getPaidAmount(), o.getCreatedAt(),
                o.getDropOffDate(), o.getReadyDate(), o.getDeliveredAt(), o.getComment(), items, history);
    }
}
