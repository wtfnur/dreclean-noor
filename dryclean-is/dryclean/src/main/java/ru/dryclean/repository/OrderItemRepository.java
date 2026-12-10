package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.OrderItem;

/**
 * Репозиторий позиций заказа.
 */
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {

    /** Используется ли услуга в заказах. */
    boolean existsByServiceId(Long serviceId);

    /** Используется ли ткань в заказах. */
    boolean existsByFabricId(Long fabricId);
}
