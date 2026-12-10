package ru.dryclean.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.dryclean.model.Faq;

/**
 * Вопрос FAQ (запрос и ответ).
 */
public record FaqDto(Long id,
                     @NotBlank(message = "Укажите вопрос") @Size(max = 300) String question,
                     @NotBlank(message = "Укажите ответ") @Size(max = 2000) String answer,
                     @Min(0) int sortOrder) {

    /** Преобразует сущность в DTO. */
    public static FaqDto from(Faq f) {
        return new FaqDto(f.getId(), f.getQuestion(), f.getAnswer(), f.getSortOrder());
    }
}
