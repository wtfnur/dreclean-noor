package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.Faq;

import java.util.List;

/**
 * Репозиторий вопросов FAQ.
 */
public interface FaqRepository extends JpaRepository<Faq, Long> {

    /** Возвращает вопросы в порядке сортировки. */
    List<Faq> findAllByOrderBySortOrderAscIdAsc();
}
