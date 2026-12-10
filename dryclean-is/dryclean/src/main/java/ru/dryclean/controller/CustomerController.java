package ru.dryclean.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.UserDto;
import ru.dryclean.dto.UserForm;
import ru.dryclean.model.Role;
import ru.dryclean.security.CurrentUser;
import ru.dryclean.service.UserService;

import java.util.List;

/**
 * REST-контроллер картотеки клиентов (приёмщик, админ).
 */
@RestController
@RequestMapping("/api/customers")
@PreAuthorize("hasAnyRole('RECEPTIONIST','ADMIN')")
public class CustomerController {

    private final UserService users;
    private final CurrentUser currentUser;

    public CustomerController(UserService users, CurrentUser currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    /** Поиск клиентов по ФИО, телефону или email. */
    @GetMapping
    public List<UserDto> list(@RequestParam(required = false) String q) {
        return users.search(Role.CLIENT, q);
    }

    /** Карточка клиента. */
    @GetMapping("/{id}")
    public UserDto find(@PathVariable Long id) {
        return users.find(id, Role.CLIENT);
    }

    /** Добавление клиента. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody UserForm form) {
        return users.create(form, Role.CLIENT);
    }

    /** Изменение клиента. */
    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UserForm form) {
        return users.update(id, form, Role.CLIENT);
    }

    /** Удаление клиента (если у него нет заказов и отзывов). */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        users.delete(id, Role.CLIENT, currentUser.entity().getId());
        return ResponseEntity.noContent().build();
    }
}
