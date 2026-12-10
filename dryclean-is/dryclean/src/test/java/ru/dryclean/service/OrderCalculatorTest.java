package ru.dryclean.service;

import org.junit.jupiter.api.Test;
import ru.dryclean.model.CleaningService;
import ru.dryclean.model.OrderItem;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Модульные тесты расчёта стоимости и даты готовности заказа.
 */
class OrderCalculatorTest {

    private final OrderCalculator calc = new OrderCalculator();

    /** Создаёт позицию заказа с ценой, количеством и сроком услуги. */
    private OrderItem item(String price, int qty, int days) {
        CleaningService s = new CleaningService();
        s.setTurnaroundDays(days);
        s.setPrice(new BigDecimal(price));
        OrderItem i = new OrderItem();
        i.setService(s);
        i.setPrice(new BigDecimal(price));
        i.setQuantity(qty);
        return i;
    }

    @Test
    void totalWithoutUrgencyAndDiscount() {
        List<OrderItem> items = List.of(item("1200", 1, 3), item("500", 2, 2));
        assertThat(calc.total(items, false, 0)).isEqualByComparingTo("2200.00");
    }

    @Test
    void urgentAddsFiftyPercentAndDiscountApplies() {
        List<OrderItem> items = List.of(item("1000", 2, 3));
        // 2000 × 1,5 = 3000; скидка 10% → 2700
        assertThat(calc.total(items, true, 10)).isEqualByComparingTo("2700.00");
    }

    @Test
    void totalIsRoundedToKopecks() {
        assertThat(calc.total(List.of(item("333.33", 1, 1)), false, 5)).isEqualByComparingTo("316.66");
    }

    @Test
    void readyDateUsesMaxTurnaround() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        List<OrderItem> items = List.of(item("100", 1, 2), item("100", 1, 7));
        assertThat(calc.readyDate(start, items, false)).isEqualTo(LocalDate.of(2026, 12, 8));
    }

    @Test
    void urgentHalvesTurnaroundButNotLessThanOneDay() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        assertThat(calc.readyDate(start, List.of(item("100", 1, 7)), true)).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(calc.readyDate(start, List.of(item("100", 1, 1)), true)).isEqualTo(LocalDate.of(2026, 12, 2));
    }
}
