package ru.dryclean.service;

import org.springframework.stereotype.Component;
import ru.dryclean.model.OrderStatus;
import ru.dryclean.model.Role;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static ru.dryclean.model.OrderStatus.*;

/**
 * Правила допустимых переходов статусов заказа и права ролей на них.
 * REQUESTED → ACCEPTED → IN_PROGRESS → READY → DELIVERED (+ CANCELLED, DAMAGED).
 */
@Component
public class StatusTransitions {

    private final Map<OrderStatus, Set<OrderStatus>> allowed = new EnumMap<>(OrderStatus.class);

    /** Заполняет таблицу допустимых переходов. */
    public StatusTransitions() {
        allowed.put(REQUESTED, EnumSet.of(ACCEPTED, CANCELLED));
        allowed.put(ACCEPTED, EnumSet.of(IN_PROGRESS, CANCELLED));
        allowed.put(IN_PROGRESS, EnumSet.of(READY, DAMAGED));
        allowed.put(READY, EnumSet.of(DELIVERED));
        allowed.put(DAMAGED, EnumSet.of(DELIVERED));
        allowed.put(DELIVERED, EnumSet.noneOf(OrderStatus.class));
        allowed.put(CANCELLED, EnumSet.noneOf(OrderStatus.class));
    }

    /** Разрешён ли переход из одного статуса в другой. */
    public boolean isAllowed(OrderStatus from, OrderStatus to) {
        return allowed.getOrDefault(from, Set.of()).contains(to);
    }

    /** Может ли роль выполнить переход в указанный статус. */
    public boolean canRoleSet(Role role, OrderStatus to) {
        return switch (role) {
            case ADMIN -> true;
            case RECEPTIONIST -> to == ACCEPTED || to == CANCELLED || to == DELIVERED;
            case TECHNICIAN -> to == IN_PROGRESS || to == READY || to == DAMAGED;
            case CLIENT -> to == CANCELLED;
        };
    }

    /** Возвращает следующие возможные статусы. */
    public Set<OrderStatus> next(OrderStatus from) {
        return allowed.getOrDefault(from, Set.of());
    }
}
