package ru.dryclean.service;

import org.junit.jupiter.api.Test;
import ru.dryclean.model.Role;

import static org.assertj.core.api.Assertions.assertThat;
import static ru.dryclean.model.OrderStatus.*;

/**
 * Модульные тесты правил перехода статусов заказа.
 */
class StatusTransitionsTest {

    private final StatusTransitions t = new StatusTransitions();

    @Test
    void mainLifecycleIsAllowed() {
        assertThat(t.isAllowed(REQUESTED, ACCEPTED)).isTrue();
        assertThat(t.isAllowed(ACCEPTED, IN_PROGRESS)).isTrue();
        assertThat(t.isAllowed(IN_PROGRESS, READY)).isTrue();
        assertThat(t.isAllowed(READY, DELIVERED)).isTrue();
        assertThat(t.isAllowed(IN_PROGRESS, DAMAGED)).isTrue();
        assertThat(t.isAllowed(REQUESTED, CANCELLED)).isTrue();
    }

    @Test
    void skippingStepsIsForbidden() {
        assertThat(t.isAllowed(REQUESTED, READY)).isFalse();
        assertThat(t.isAllowed(ACCEPTED, DELIVERED)).isFalse();
        assertThat(t.isAllowed(DELIVERED, IN_PROGRESS)).isFalse();
        assertThat(t.isAllowed(CANCELLED, ACCEPTED)).isFalse();
        assertThat(t.isAllowed(IN_PROGRESS, CANCELLED)).isFalse();
    }

    @Test
    void rolesHaveOwnTransitions() {
        assertThat(t.canRoleSet(Role.TECHNICIAN, READY)).isTrue();
        assertThat(t.canRoleSet(Role.TECHNICIAN, DELIVERED)).isFalse();
        assertThat(t.canRoleSet(Role.RECEPTIONIST, ACCEPTED)).isTrue();
        assertThat(t.canRoleSet(Role.RECEPTIONIST, READY)).isFalse();
        assertThat(t.canRoleSet(Role.CLIENT, CANCELLED)).isTrue();
        assertThat(t.canRoleSet(Role.ADMIN, DAMAGED)).isTrue();
    }
}
