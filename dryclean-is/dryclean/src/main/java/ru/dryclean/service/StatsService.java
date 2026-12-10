package ru.dryclean.service;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.StatsDto;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.repository.OrderRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Сервис статистики: агрегирующие запросы (COUNT, SUM, AVG, MIN, MAX, GROUP BY) и экспорт в CSV.
 */
@Service
@Transactional(readOnly = true)
public class StatsService {

    private final OrderRepository orders;

    public StatsService(OrderRepository orders) {
        this.orders = orders;
    }

    /** Собирает статистику за период [from; to] включительно. */
    public StatsDto stats(LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new BusinessException("Дата начала периода позже даты окончания");
        }
        LocalDateTime f = from.atStartOfDay();
        LocalDateTime t = to.plusDays(1).atStartOfDay();
        OrderStatus cancelled = OrderStatus.CANCELLED;

        Object[] s = orders.summary(f, t, cancelled).get(0);
        StatsDto.Summary summary = new StatsDto.Summary(((Number) s[0]).longValue(), money(s[1]), money(s[2]),
                money(s[3]), money(s[4]));

        List<StatsDto.Count> byStatus = orders.countByStatus(f, t).stream()
                .map(r -> new StatsDto.Count(r[0].toString(), ((Number) r[1]).longValue())).toList();

        List<StatsDto.Month> byMonth = orders.revenueByMonth(f, t, cancelled).stream()
                .map(r -> new StatsDto.Month(String.format("%04d-%02d", ((Number) r[0]).intValue(), ((Number) r[1]).intValue()),
                        money(r[2]), ((Number) r[3]).longValue())).toList();

        List<StatsDto.TopService> top = orders.topServices(f, t, cancelled, PageRequest.of(0, 5)).stream()
                .map(r -> new StatsDto.TopService((String) r[0], ((Number) r[1]).longValue(), ((Number) r[2]).longValue()))
                .toList();

        return new StatsDto(from, to, summary, byStatus, byMonth, top, processingTime(f, t));
    }

    /** Среднее время от приёма (ACCEPTED) до готовности (READY) в часах по филиалам. */
    private List<StatsDto.BranchTime> processingTime(LocalDateTime f, LocalDateTime t) {
        Map<String, List<Long>> perBranch = new TreeMap<>();
        for (Object[] r : orders.processingTimes(f, t, OrderStatus.ACCEPTED, OrderStatus.READY)) {
            if (r[1] == null || r[2] == null) {
                continue;
            }
            long minutes = Duration.between((LocalDateTime) r[1], (LocalDateTime) r[2]).toMinutes();
            perBranch.computeIfAbsent((String) r[0], k -> new ArrayList<>()).add(minutes);
        }
        List<StatsDto.BranchTime> result = new ArrayList<>();
        perBranch.forEach((branch, list) -> {
            double avgHours = list.stream().mapToLong(Long::longValue).average().orElse(0) / 60.0;
            result.add(new StatsDto.BranchTime(branch, Math.round(avgHours * 10) / 10.0, list.size()));
        });
        return result;
    }

    /** Формирует CSV-файл со статистикой (разделитель «;», кодировка UTF-8 с BOM для Excel). */
    public String csv(LocalDate from, LocalDate to) {
        StatsDto st = stats(from, to);
        StringBuilder sb = new StringBuilder("﻿");
        sb.append("Статистика за период;").append(from).append(" — ").append(to).append('\n');
        sb.append("Количество заказов;").append(st.summary().ordersCount()).append('\n');
        sb.append("Выручка;").append(st.summary().revenue()).append('\n');
        sb.append("Средний чек;").append(st.summary().avgOrder()).append('\n');
        sb.append("Минимальный заказ;").append(st.summary().minOrder()).append('\n');
        sb.append("Максимальный заказ;").append(st.summary().maxOrder()).append("\n\n");
        sb.append("Статус;Количество\n");
        st.byStatus().forEach(c -> sb.append(c.key()).append(';').append(c.count()).append('\n'));
        sb.append("\nМесяц;Выручка;Заказов\n");
        st.revenueByMonth().forEach(m -> sb.append(m.month()).append(';').append(m.revenue()).append(';').append(m.orders()).append('\n'));
        sb.append("\nУслуга;Заказов;Количество вещей\n");
        st.topServices().forEach(x -> sb.append(csvText(x.name())).append(';').append(x.orders()).append(';').append(x.quantity()).append('\n'));
        sb.append("\nФилиал;Среднее время обработки, ч;Заказов\n");
        st.processingTime().forEach(b -> sb.append(csvText(b.branch())).append(';').append(b.avgHours()).append(';').append(b.orders()).append('\n'));
        return sb.toString();
    }

    /** Экранирует текст для CSV. */
    private String csvText(String s) {
        return "\"" + s.replace("\"", "\"\"") + "\"";
    }

    /** Приводит число из запроса к денежному формату. */
    private BigDecimal money(Object o) {
        if (o == null) {
            return BigDecimal.ZERO.setScale(2);
        }
        BigDecimal v = o instanceof BigDecimal b ? b : new BigDecimal(o.toString());
        return v.setScale(2, RoundingMode.HALF_UP);
    }
}
