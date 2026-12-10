package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import ru.dryclean.model.CleaningService;

/**
 * Репозиторий услуг. Поддерживает фильтрацию через Specifications.
 */
public interface CleaningServiceRepository extends JpaRepository<CleaningService, Long>,
        JpaSpecificationExecutor<CleaningService> {

    /** Проверяет, есть ли услуги в категории. */
    boolean existsByCategoryId(Long categoryId);
}
