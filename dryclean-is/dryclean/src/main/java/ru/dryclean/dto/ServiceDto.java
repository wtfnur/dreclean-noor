package ru.dryclean.dto;

import jakarta.validation.constraints.*;
import ru.dryclean.model.CleaningService;

import java.math.BigDecimal;

/**
 * Услуга химчистки (запрос и ответ).
 */
public record ServiceDto(Long id,
                         @NotNull(message = "Выберите категорию") Long categoryId,
                         String categoryName,
                         @NotBlank(message = "Укажите название") @Size(max = 150) String name,
                         @Size(max = 1000) String description,
                         @NotNull(message = "Укажите цену") @DecimalMin(value = "0", message = "Цена не может быть отрицательной") @Digits(integer = 8, fraction = 2) BigDecimal price,
                         @Min(value = 1, message = "Срок — не менее 1 дня") @Max(value = 60) int turnaroundDays,
                         boolean active) {

    /** Преобразует сущность в DTO. */
    public static ServiceDto from(CleaningService s) {
        return new ServiceDto(s.getId(), s.getCategory().getId(), s.getCategory().getName(), s.getName(),
                s.getDescription(), s.getPrice(), s.getTurnaroundDays(), s.isActive());
    }
}
