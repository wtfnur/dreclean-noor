package ru.dryclean.dto;

import org.springframework.data.domain.Page;

import java.util.List;

/**
 * Страница результатов с данными для пагинации.
 */
public record PageDto<T>(List<T> content, int page, int size, long totalElements, int totalPages) {

    /** Создаёт DTO из страницы Spring Data. */
    public static <T> PageDto<T> of(Page<T> p) {
        return new PageDto<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages());
    }
}
