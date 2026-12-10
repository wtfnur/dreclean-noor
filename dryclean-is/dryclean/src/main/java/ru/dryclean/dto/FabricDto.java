package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import ru.dryclean.model.Fabric;

/**
 * Ткань и рекомендации по уходу (запрос и ответ).
 */
public record FabricDto(Long id,
                        @NotBlank(message = "Укажите название") @Size(max = 100) String name,
                        @Size(max = 2000) String careRecommendations) {

    /** Преобразует сущность в DTO. */
    public static FabricDto from(Fabric f) {
        return new FabricDto(f.getId(), f.getName(), f.getCareRecommendations());
    }
}
