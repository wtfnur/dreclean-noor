package ru.dryclean.dto;

import ru.dryclean.model.Review;

import java.time.LocalDateTime;

/**
 * Отзыв для ответа API.
 */
public record ReviewDto(Long id, String clientName, int rating, String text, boolean published,
                        LocalDateTime createdAt) {

    /** Преобразует сущность в DTO. */
    public static ReviewDto from(Review r) {
        return new ReviewDto(r.getId(), r.getClient().getFullName(), r.getRating(), r.getText(),
                r.isPublished(), r.getCreatedAt());
    }
}
