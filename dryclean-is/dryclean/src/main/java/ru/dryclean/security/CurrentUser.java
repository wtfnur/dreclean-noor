package ru.dryclean.security;

import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.User;
import ru.dryclean.repository.UserRepository;

import java.util.Optional;

/**
 * Помощник для получения текущего авторизованного пользователя.
 */
@Component
public class CurrentUser {

    private final UserRepository users;

    public CurrentUser(UserRepository users) {
        this.users = users;
    }

    /** Возвращает данные текущего пользователя, если он вошёл в систему. */
    public Optional<AppUserDetails> details() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || auth instanceof AnonymousAuthenticationToken
                || !(auth.getPrincipal() instanceof AppUserDetails d)) {
            return Optional.empty();
        }
        return Optional.of(d);
    }

    /** Возвращает сущность текущего пользователя или бросает исключение. */
    public User entity() {
        Long id = details().orElseThrow(() -> new NotFoundException("Пользователь не авторизован")).getId();
        return users.findById(id).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }
}
