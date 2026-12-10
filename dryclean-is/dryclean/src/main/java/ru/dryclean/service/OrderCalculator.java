package ru.dryclean.service;

import org.springframework.stereotype.Component;
import ru.dryclean.model.OrderItem;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

/**
 * Расчёт стоимости и даты готовности заказа.
 * Формула: сумма(цена × количество) × (1,5 при срочности) × (1 − скидка/100).
 */
@Component
public class OrderCalculator {

    /** Наценка за срочность (+50%). */
    public static final BigDecimal URGENT_FACTOR = new BigDecimal("1.5");

    /** Считает итоговую сумму заказа с учётом срочности и скидки. */
    public BigDecimal total(List<OrderItem> items, boolean urgent, int discountPercent) {
        BigDecimal sum = items.stream()
                .map(i -> i.getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (urgent) {
            sum = sum.multiply(URGENT_FACTOR);
        }
        BigDecimal factor = BigDecimal.valueOf(100 - discountPercent).divide(BigDecimal.valueOf(100));
        return sum.multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Считает дату готовности: дата начала + максимальный срок среди услуг;
     * при срочном заказе срок сокращается вдвое (не меньше 1 дня).
     */
    public LocalDate readyDate(LocalDate start, List<OrderItem> items, boolean urgent) {
        int days = items.stream().mapToInt(i -> i.getService().getTurnaroundDays()).max().orElse(1);
        if (urgent) {
            days = Math.max(1, (days + 1) / 2);
        }
        return start.plusDays(days);
    }
}
