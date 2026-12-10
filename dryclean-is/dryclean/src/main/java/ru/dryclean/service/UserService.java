package ru.dryclean.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.ProfileForm;
import ru.dryclean.dto.RegisterRequest;
import ru.dryclean.dto.UserDto;
import ru.dryclean.dto.UserForm;
import ru.dryclean.exception.BusinessException;
import ru.dryclean.exception.ConflictException;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.Role;
import ru.dryclean.model.User;
import ru.dryclean.repository.OrderRepository;
import ru.dryclean.repository.ReviewRepository;
import ru.dryclean.repository.UserRepository;

import java.util.List;

/**
 * Сервис пользователей: регистрация, профиль, управление клиентами и сотрудниками.
 */
@Service
@Transactional
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);

    private final UserRepository users;
    private final OrderRepository orders;
    private final ReviewRepository reviews;
    private final PasswordEncoder encoder;

    public UserService(UserRepository users, OrderRepository orders, ReviewRepository reviews, PasswordEncoder encoder) {
        this.users = users;
        this.orders = orders;
        this.reviews = reviews;
        this.encoder = encoder;
    }

    /** Регистрирует нового клиента с ролью CLIENT. */
    public UserDto register(RegisterRequest req) {
        checkUnique(req.email(), req.phone(), null);
        User u = new User();
        u.setFullName(req.fullName().trim());
        u.setPhone(req.phone().trim());
        u.setEmail(req.email().trim().toLowerCase());
        u.setPasswordHash(encoder.encode(req.password()));
        u.setRole(Role.CLIENT);
        log.info("Зарегистрирован новый клиент {}", u.getEmail());
        return UserDto.from(users.save(u));
    }

    /** Обновляет профиль текущего пользователя. */
    public UserDto updateProfile(Long userId, ProfileForm form) {
        User u = get(userId);
        checkUnique(form.email(), form.phone(), userId);
        u.setFullName(form.fullName().trim());
        u.setPhone(form.phone().trim());
        u.setEmail(form.email().trim().toLowerCase());
        if (form.password() != null && !form.password().isBlank()) {
            if (form.password().length() < 8) {
                throw new BusinessException("Пароль должен быть не короче 8 символов");
            }
            u.setPasswordHash(encoder.encode(form.password()));
        }
        return UserDto.from(u);
    }

    /** Поиск пользователей (или только клиентов) по строке. */
    @Transactional(readOnly = true)
    public List<UserDto> search(Role role, String q) {
        return users.search(role, q == null ? "" : q.trim()).stream().map(UserDto::from).toList();
    }

    /** Возвращает пользователя по id. */
    @Transactional(readOnly = true)
    public UserDto find(Long id, Role requiredRole) {
        User u = get(id);
        if (requiredRole != null && u.getRole() != requiredRole) {
            throw new NotFoundException("Клиент не найден");
        }
        return UserDto.from(u);
    }

    /** Создаёт пользователя. Если роль задана принудительно (для приёмщика — CLIENT), берёт её. */
    public UserDto create(UserForm form, Role forcedRole) {
        if (form.password() == null || form.password().isBlank()) {
            throw new BusinessException("Укажите пароль (не короче 8 символов)");
        }
        checkUnique(form.email(), form.phone(), null);
        User u = new User();
        apply(u, form, forcedRole);
        u.setPasswordHash(encoder.encode(form.password()));
        return UserDto.from(users.save(u));
    }

    /** Обновляет пользователя. */
    public UserDto update(Long id, UserForm form, Role forcedRole) {
        User u = get(id);
        if (forcedRole != null && u.getRole() != forcedRole) {
            throw new NotFoundException("Клиент не найден");
        }
        checkUnique(form.email(), form.phone(), id);
        apply(u, form, forcedRole);
        if (form.password() != null && !form.password().isBlank()) {
            u.setPasswordHash(encoder.encode(form.password()));
        }
        return UserDto.from(u);
    }

    /** Удаляет пользователя, если на него нет ссылок. */
    public void delete(Long id, Role forcedRole, Long currentUserId) {
        User u = get(id);
        if (forcedRole != null && u.getRole() != forcedRole) {
            throw new NotFoundException("Клиент не найден");
        }
        if (id.equals(currentUserId)) {
            throw new BusinessException("Нельзя удалить собственную учётную запись");
        }
        if (orders.existsByClientId(id) || orders.existsByReceptionistId(id) || reviews.existsByClientId(id)) {
            throw new ConflictException("Пользователь связан с заказами или отзывами — удалить нельзя. Заблокируйте его вместо удаления.");
        }
        users.delete(u);
    }

    /** Возвращает сущность пользователя по id. */
    @Transactional(readOnly = true)
    public User get(Long id) {
        return users.findById(id).orElseThrow(() -> new NotFoundException("Пользователь не найден"));
    }

    private void apply(User u, UserForm form, Role forcedRole) {
        u.setFullName(form.fullName().trim());
        u.setPhone(form.phone().trim());
        u.setEmail(form.email().trim().toLowerCase());
        Role role = forcedRole != null ? forcedRole : form.role();
        if (role == null) {
            throw new BusinessException("Выберите роль");
        }
        u.setRole(role);
        if (form.enabled() != null) {
            u.setEnabled(form.enabled());
        }
    }

    /** Проверяет уникальность email и телефона. */
    private void checkUnique(String email, String phone, Long selfId) {
        users.findByEmailIgnoreCase(email.trim()).filter(x -> !x.getId().equals(selfId)).ifPresent(x -> {
            throw new ConflictException("Пользователь с таким email уже существует");
        });
        users.findByPhone(phone.trim()).filter(x -> !x.getId().equals(selfId)).ifPresent(x -> {
                    throw new ConflictException("Пользователь с таким телефоном уже существует");
                });
    }
}
