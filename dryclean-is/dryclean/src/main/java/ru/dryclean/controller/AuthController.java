package ru.dryclean.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.LoginRequest;
import ru.dryclean.dto.RegisterRequest;
import ru.dryclean.dto.UserDto;
import ru.dryclean.security.AppUserDetails;
import ru.dryclean.security.CurrentUser;
import ru.dryclean.service.UserService;

/**
 * REST-контроллер аутентификации: регистрация, вход, выход, текущий пользователь.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserService userService;
    private final AuthenticationManager authManager;
    private final SecurityContextRepository contextRepository;
    private final CurrentUser currentUser;

    public AuthController(UserService userService, AuthenticationManager authManager,
                          SecurityContextRepository contextRepository, CurrentUser currentUser) {
        this.userService = userService;
        this.authManager = authManager;
        this.contextRepository = contextRepository;
        this.currentUser = currentUser;
    }

    /** Регистрация клиента с последующим автоматическим входом. */
    @PostMapping("/register")
    public ResponseEntity<UserDto> register(@Valid @RequestBody RegisterRequest req,
                                            HttpServletRequest request, HttpServletResponse response) {
        userService.register(req);
        UserDto me = authenticate(req.email(), req.password(), request, response);
        return ResponseEntity.status(HttpStatus.CREATED).body(me);
    }

    /** Вход по email и паролю; создаёт сессию. */
    @PostMapping("/login")
    public UserDto login(@Valid @RequestBody LoginRequest req, HttpServletRequest request, HttpServletResponse response) {
        return authenticate(req.email(), req.password(), request, response);
    }

    /** Выход: завершает сессию. */
    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.noContent().build();
    }

    /** Данные текущего пользователя (204, если гость). */
    @GetMapping("/me")
    public ResponseEntity<UserDto> me() {
        return currentUser.details()
                .map(d -> ResponseEntity.ok(UserDto.from(userService.get(d.getId()))))
                .orElse(ResponseEntity.noContent().build());
    }

    /** Проверяет логин/пароль и сохраняет контекст безопасности в сессии. */
    private UserDto authenticate(String email, String password, HttpServletRequest request, HttpServletResponse response) {
        Authentication auth = authManager.authenticate(
                UsernamePasswordAuthenticationToken.unauthenticated(email.trim(), password));
        // Защита от фиксации сессии: новый идентификатор сессии после входа
        if (request.getSession(false) != null) {
            request.changeSessionId();
        } else {
            request.getSession(true);
        }
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        contextRepository.saveContext(context, request, response);
        return UserDto.from(userService.get(((AppUserDetails) auth.getPrincipal()).getId()));
    }
}
