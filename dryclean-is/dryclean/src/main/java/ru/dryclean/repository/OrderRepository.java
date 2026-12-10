package ru.dryclean.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dryclean.model.Order;
import ru.dryclean.model.OrderStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Репозиторий заказов. Содержит агрегирующие запросы для статистики.
 */
public interface OrderRepository extends JpaRepository<Order, Long>, JpaSpecificationExecutor<Order> {

    /** Поиск заказа по номеру. */
    Optional<Order> findByOrderNumber(String orderNumber);

    /** Заказы клиента, новые сначала. */
    List<Order> findByClientIdOrderByCreatedAtDesc(Long clientId);

    /** Есть ли заказы у клиента. */
    boolean existsByClientId(Long clientId);

    /** Есть ли заказы, принятые сотрудником. */
    boolean existsByReceptionistId(Long receptionistId);

    /** Есть ли заказы в филиале. */
    boolean existsByBranchId(Long branchId);

    /** Количество, сумма, среднее, минимум и максимум стоимости заказов за период (без отменённых). */
    @Query("""
            select count(o), coalesce(sum(o.totalAmount), 0), coalesce(avg(o.totalAmount), 0),
                   coalesce(min(o.totalAmount), 0), coalesce(max(o.totalAmount), 0)
            from Order o
            where o.createdAt >= :from and o.createdAt < :to and o.status <> :excluded""")
    List<Object[]> summary(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                           @Param("excluded") OrderStatus excluded);

    /** Количество заказов по статусам за период. */
    @Query("""
            select o.status, count(o) from Order o
            where o.createdAt >= :from and o.createdAt < :to
            group by o.status order by count(o) desc""")
    List<Object[]> countByStatus(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /** Выручка по месяцам за период (без отменённых). */
    @Query("""
            select year(o.createdAt), month(o.createdAt), sum(o.totalAmount), count(o) from Order o
            where o.createdAt >= :from and o.createdAt < :to and o.status <> :excluded
            group by year(o.createdAt), month(o.createdAt)
            order by year(o.createdAt), month(o.createdAt)""")
    List<Object[]> revenueByMonth(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                  @Param("excluded") OrderStatus excluded);

    /** Топ услуг по количеству заказов за период. */
    @Query("""
            select s.name, count(distinct o.id), sum(i.quantity) from OrderItem i
            join i.order o join i.service s
            where o.createdAt >= :from and o.createdAt < :to and o.status <> :excluded
            group by s.name order by count(distinct o.id) desc, sum(i.quantity) desc""")
    List<Object[]> topServices(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                               @Param("excluded") OrderStatus excluded, Pageable pageable);

    /**
     * Для каждого заказа, дошедшего до статуса READY, возвращает филиал,
     * время приёма (ACCEPTED) и время готовности (READY).
     */
    @Query("""
            select b.address,
                   (select min(h1.changedAt) from OrderStatusHistory h1 where h1.order = o and h1.status = :accepted),
                   (select min(h2.changedAt) from OrderStatusHistory h2 where h2.order = o and h2.status = :ready)
            from Order o join o.branch b
            where o.createdAt >= :from and o.createdAt < :to
              and exists (select 1 from OrderStatusHistory h3 where h3.order = o and h3.status = :ready)""")
    List<Object[]> processingTimes(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to,
                                   @Param("accepted") OrderStatus accepted, @Param("ready") OrderStatus ready);
}
