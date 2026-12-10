package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.Category;

/**
 * Репозиторий категорий услуг.
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** Проверяет, существует ли категория с таким названием. */
    boolean existsByNameIgnoreCase(String name);
}
