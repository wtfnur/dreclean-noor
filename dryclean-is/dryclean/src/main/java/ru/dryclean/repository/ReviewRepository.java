package ru.dryclean.repository;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.Review;

import java.util.List;

/**
 * Репозиторий отзывов.
 */
public interface ReviewRepository extends JpaRepository<Review, Long> {

    /** Опубликованные отзывы, новые сначала. */
    @EntityGraph(attributePaths = "client")
    List<Review> findByPublishedTrueOrderByCreatedAtDesc();

    /** Все отзывы для модерации. */
    @EntityGraph(attributePaths = "client")
    List<Review> findAllByOrderByCreatedAtDesc();

    /** Проверяет, есть ли отзывы пользователя. */
    boolean existsByClientId(Long clientId);
}
