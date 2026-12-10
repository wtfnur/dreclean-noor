package ru.dryclean.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import ru.dryclean.model.Branch;

/**
 * Филиал химчистки (запрос и ответ).
 */
public record BranchDto(Long id,
                        @NotBlank(message = "Укажите адрес") @Size(max = 255) String address,
                        @NotBlank(message = "Укажите часы работы") @Size(max = 100) String openingHours,
                        @NotBlank(message = "Укажите телефон") @Pattern(regexp = ValidationPatterns.PHONE, message = ValidationPatterns.PHONE_MESSAGE) String phone) {

    /** Преобразует сущность в DTO. */
    public static BranchDto from(Branch b) {
        return new BranchDto(b.getId(), b.getAddress(), b.getOpeningHours(), b.getPhone());
    }
}
