package ru.dryclean.dto;

import ru.dryclean.model.CallbackRequest;

import java.time.LocalDateTime;

/**
 * Заявка на обратный звонок для ответа API.
 */
public record CallbackDto(Long id, String name, String phone, String comment, boolean handled,
                          LocalDateTime createdAt) {

    /** Преобразует сущность в DTO. */
    public static CallbackDto from(CallbackRequest c) {
        return new CallbackDto(c.getId(), c.getName(), c.getPhone(), c.getComment(), c.isHandled(), c.getCreatedAt());
    }
}
