package ru.dryclean.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.dryclean.dto.PaymentForm;
import ru.dryclean.dto.StatusChangeForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.*;
import ru.dryclean.repository.OrderRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

/**
 * Модульные тесты бизнес-правил сервиса заказов (с заглушками Mockito).
 */
@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    @Mock
    private OrderRepository orders;
    @Mock
    private CatalogService catalog;
    @Mock
    private ReferenceService reference;
    @Mock
    private UserService users;

    private OrderService service;
    private Order order;
    private User client;

    /** Создаёт пользователя с ролью. */
    private static User user(long id, Role role) {
        User u = new User();
        u.setId(id);
        u.setRole(role);
        u.setEmail("u" + id + "@test.ru");
        u.setFullName("Пользователь " + id);
        u.setPhone("+7900000000" + id);
        return u;
    }

    @BeforeEach
    void setUp() {
        service = new OrderService(orders, catalog, reference, users, new OrderCalculator(), new StatusTransitions());
        client = user(4, Role.CLIENT);
        order = new Order();
        order.setId(1L);
        order.setOrderNumber("DC-00001");
        order.setClient(client);
        Branch b = new Branch();
        b.setId(1L);
        b.setAddress("Адрес");
        order.setBranch(b);
        order.setStatus(OrderStatus.READY);
        order.setTotalAmount(new BigDecimal("1000.00"));
        order.setPaidAmount(new BigDecimal("400.00"));
    }

    @Test
    void paymentCannotExceedTotal() {
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.pay(1L, new PaymentForm(new BigDecimal("700"))))
                .isInstanceOf(BusinessException.class).hasMessageContaining("превышает");
    }

    @Test
    void paymentIsAdded() {
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThat(service.pay(1L, new PaymentForm(new BigDecimal("600"))).paidAmount()).isEqualByComparingTo("1000");
    }

    @Test
    void cannotDeliverUnpaidOrder() {
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.deliver(user(2, Role.RECEPTIONIST), 1L))
                .isInstanceOf(BusinessException.class).hasMessageContaining("не полностью");
    }

    @Test
    void deliverPaidReadyOrderWritesHistory() {
        order.setPaidAmount(new BigDecimal("1000.00"));
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        var dto = service.deliver(user(2, Role.RECEPTIONIST), 1L);
        assertThat(dto.status()).isEqualTo(OrderStatus.DELIVERED);
        assertThat(dto.deliveredAt()).isNotNull();
        assertThat(order.getHistory()).hasSize(1);
    }

    @Test
    void technicianCannotSkipStatuses() {
        order.setStatus(OrderStatus.ACCEPTED);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.changeStatus(user(3, Role.TECHNICIAN), 1L, new StatusChangeForm(OrderStatus.READY, null)))
                .isInstanceOf(BusinessException.class).hasMessageContaining("Недопустимый переход");
    }

    @Test
    void technicianCannotAcceptOrders() {
        order.setStatus(OrderStatus.REQUESTED);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.changeStatus(user(3, Role.TECHNICIAN), 1L, new StatusChangeForm(OrderStatus.ACCEPTED, null)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void clientCannotCancelSomeoneElsesOrder() {
        order.setStatus(OrderStatus.REQUESTED);
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.cancelByClient(user(5, Role.CLIENT), 1L)).isInstanceOf(NotFoundException.class);
    }

    @Test
    void clientCanCancelOnlyRequestedOrder() {
        when(orders.findById(1L)).thenReturn(Optional.of(order));
        assertThatThrownBy(() -> service.cancelByClient(client, 1L)).isInstanceOf(BusinessException.class);
        order.setStatus(OrderStatus.REQUESTED);
        assertThat(service.cancelByClient(client, 1L).status()).isEqualTo(OrderStatus.CANCELLED);
    }

    @Test
    void trackRequiresMatchingPhone() {
        when(orders.findByOrderNumber("DC-00001")).thenReturn(Optional.of(order));
        assertThat(service.track("dc-00001", "+7 (900) 000-00-04").status()).isEqualTo(OrderStatus.READY);
        assertThatThrownBy(() -> service.track("DC-00001", "+79991112233")).isInstanceOf(NotFoundException.class);
    }
}
