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
 * REST-контроллер управления пользователями и ролями (только администратор).
 */
@RestController
@RequestMapping("/api/users")
@PreAuthorize("hasRole('ADMIN')")
public class UserController {

    private final UserService users;
    private final CurrentUser currentUser;

    public UserController(UserService users, CurrentUser currentUser) {
        this.users = users;
        this.currentUser = currentUser;
    }

    /** Список пользователей с фильтром по роли и строке поиска. */
    @GetMapping
    public List<UserDto> list(@RequestParam(required = false) Role role, @RequestParam(required = false) String q) {
        return users.search(role, q);
    }

    /** Создание пользователя с указанной ролью. */
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserDto create(@Valid @RequestBody UserForm form) {
        return users.create(form, null);
    }

    /** Изменение пользователя и его роли. */
    @PutMapping("/{id}")
    public UserDto update(@PathVariable Long id, @Valid @RequestBody UserForm form) {
        return users.update(id, form, null);
    }

    /** Удаление пользователя. */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        users.delete(id, null, currentUser.entity().getId());
        return ResponseEntity.noContent().build();
    }
}
