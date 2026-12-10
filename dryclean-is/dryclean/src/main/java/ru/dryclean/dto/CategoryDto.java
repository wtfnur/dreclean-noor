package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.dryclean.model.Category;

/**
 * Категория услуг (запрос и ответ).
 */
public record CategoryDto(Long id,
                          @NotBlank(message = "Укажите название") @Size(max = 100) String name) {

    /** Преобразует сущность в DTO. */
    public static CategoryDto from(Category c) {
        return new CategoryDto(c.getId(), c.getName());
    }
}
