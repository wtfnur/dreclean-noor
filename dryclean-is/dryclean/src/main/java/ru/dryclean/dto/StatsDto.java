package ru.dryclean.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Статистика за период: сводка, заказы по статусам, выручка по месяцам,
 * топ услуг и среднее время обработки по филиалам.
 */
public record StatsDto(LocalDate from, LocalDate to, Summary summary, List<Count> byStatus,
                       List<Month> revenueByMonth, List<TopService> topServices,
                       List<BranchTime> processingTime) {

    /** Сводные показатели. */
    public record Summary(long ordersCount, BigDecimal revenue, BigDecimal avgOrder,
                          BigDecimal minOrder, BigDecimal maxOrder) {
    }

    /** Количество по ключу (например, по статусу). */
    public record Count(String key, long count) {
    }

    /** Выручка за месяц. */
    public record Month(String month, BigDecimal revenue, long orders) {
    }

    /** Услуга и число заказов с ней. */
    public record TopService(String name, long orders, long quantity) {
    }

    /** Среднее время обработки (приём → готовность) в часах по филиалу. */
    public record BranchTime(String branch, double avgHours, long orders) {
    }
}
