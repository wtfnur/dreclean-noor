package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.*;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.security.CurrentUser;
import ru.dryclean.service.OrderService;

import java.time.LocalDate;
import java.util.List;

/**
 * REST-контроллер заказов для сотрудников и отслеживания заказа гостем.
 */
@RestController
@RequestMapping("/api/orders")
public class OrderController {

    private final OrderService orders;
    private final CurrentUser currentUser;

    public OrderController(OrderService orders, CurrentUser currentUser) {
        this.orders = orders;
        this.currentUser = currentUser;
    }

    /** Отслеживание заказа по номеру и телефону (доступно всем). */
    @GetMapping("/track")
    public TrackDto track(@RequestParam String number, @RequestParam String phone) {
        return orders.track(number, phone);
    }

    /**
     * Таблица заказов с многокритериальным фильтром (статусы, филиал, период, клиент, номер),
     * сортировкой (date|total|status|number|ready[,desc]) и пагинацией.
     */
    @GetMapping
    @PreAuthorize("hasAnyRole('RECEPTIONIST','TECHNICIAN','ADMIN')")
    public PageDto<OrderDto> search(@RequestParam(required = false) List<OrderStatus> status,
                                    @RequestParam(required = false) Long branch,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                    @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate readyTo,
                                    @RequestParam(required = false) Long clientId,
                                    @RequestParam(required = false) String client,
                                    @RequestParam(required = false) String number,
                                    @RequestParam(required = false) String sort,
                                    @RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size) {
        return orders.search(status, branch, from, to, clientId, client, number, readyTo, sort, page, size);
    }

    /** Карточка заказа. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','TECHNICIAN','ADMIN')")
    public OrderDto find(@PathVariable Long id) {
        return orders.find(id);
    }

    /** Оформление нового заказа приёмщиком. */
    @PostMapping
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto create(@Valid @RequestBody OrderForm form) {
        return orders.create(currentUser.entity(), form);
    }

    /** Редактирование заказа. */
    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public OrderDto update(@PathVariable Long id, @Valid @RequestBody OrderForm form) {
        return orders.update(id, form);
    }

    /** Смена статуса (только допустимые переходы). */
    @PostMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','TECHNICIAN','ADMIN')")
    public OrderDto changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeForm form) {
        return orders.changeStatus(currentUser.entity(), id, form);
    }

    /** Внесение оплаты. */
    @PostMapping("/{id}/payment")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public OrderDto pay(@PathVariable Long id, @Valid @RequestBody PaymentForm form) {
        return orders.pay(id, form);
    }

    /** Выдача заказа клиенту. */
    @PostMapping("/{id}/deliver")
    @PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
    public OrderDto deliver(@PathVariable Long id) {
        return orders.deliver(currentUser.entity(), id);
    }
}
