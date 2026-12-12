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
import ru.dryclean.service.ReviewService;
import ru.dryclean.service.UserService;

import java.time.LocalDate;
import java.util.List;

/**
 * REST-контроллер личного кабинета клиента: профиль, свои заказы, заявки, отзывы.
 */
@RestController
@RequestMapping("/api/my")
@PreAuthorize("hasRole('CLIENT')")
public class MyController {

    private final OrderService orders;
    private final ReviewService reviews;
    private final UserService users;
    private final CurrentUser currentUser;

    public MyController(OrderService orders, ReviewService reviews, UserService users, CurrentUser currentUser) {
        this.orders = orders;
        this.reviews = reviews;
        this.users = users;
        this.currentUser = currentUser;
    }

    /** Изменение собственного профиля. */
    @PutMapping("/profile")
    public UserDto updateProfile(@Valid @RequestBody ProfileForm form) {
        return users.updateProfile(currentUser.entity().getId(), form);
    }

    /** Свои заказы с фильтром по статусу и дате. */
    @GetMapping("/orders")
    public List<OrderDto> myOrders(@RequestParam(required = false) OrderStatus status,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return orders.clientOrders(currentUser.entity().getId(), status, from, to);
    }

    /** Новая онлайн-заявка. */
    @PostMapping("/orders")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderDto createRequest(@Valid @RequestBody OrderRequestForm form) {
        return orders.createRequest(currentUser.entity(), form);
    }

    /** Отмена своей заявки. */
    @PostMapping("/orders/{id}/cancel")
    public OrderDto cancel(@PathVariable Long id) {
        return orders.cancelByClient(currentUser.entity(), id);
    }

    /** Новый отзыв (публикуется после модерации). */
    @PostMapping("/reviews")
    @ResponseStatus(HttpStatus.CREATED)
    public ReviewDto review(@Valid @RequestBody ReviewForm form) {
        return reviews.create(currentUser.entity(), form);
    }
}
