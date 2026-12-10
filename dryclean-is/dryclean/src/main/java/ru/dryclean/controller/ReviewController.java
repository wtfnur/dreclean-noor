package ru.dryclean.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import ru.dryclean.dto.ReviewDto;
import ru.dryclean.service.ReviewService;

import java.util.List;
import java.util.Map;

/**
 * REST-контроллер отзывов: публичный список и модерация.
 */
@RestController
@RequestMapping("/api/reviews")
public class ReviewController {

    private final ReviewService reviews;

    public ReviewController(ReviewService reviews) {
        this.reviews = reviews;
    }

    /** Опубликованные отзывы (доступно всем). */
    @GetMapping
    public List<ReviewDto> published() {
        return reviews.published();
    }

    /** Все отзывы для модерации. */
    @GetMapping("/all")
    @PreAuthorize("hasRole('ADMIN')")
    public List<ReviewDto> all() {
        return reviews.all();
    }

    /** Публикация/скрытие отзыва (тело: {"published": true}). */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ReviewDto moderate(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        return reviews.setPublished(id, Boolean.TRUE.equals(body.get("published")));
    }

    /** Удаление отзыва. */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        reviews.delete(id);
        return ResponseEntity.noContent().build();
    }
}
