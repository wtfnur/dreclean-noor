package ru.dryclean.dto;

import ru.dryclean.model.Role;
import ru.dryclean.model.User;

import java.time.LocalDateTime;

/**
 * Данные пользователя для ответа API (без пароля).
 */
public record UserDto(Long id, String fullName, String phone, String email, Role role,
                      boolean enabled, LocalDateTime createdAt) {

    /** Преобразует сущность в DTO. */
    public static UserDto from(User u) {
        return new UserDto(u.getId(), u.getFullName(), u.getPhone(), u.getEmail(), u.getRole(),
                u.isEnabled(), u.getCreatedAt());
    }
}
