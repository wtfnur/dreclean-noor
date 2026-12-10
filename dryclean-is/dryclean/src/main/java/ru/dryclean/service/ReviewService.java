package ru.dryclean.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.dryclean.dto.ReviewDto;
import ru.dryclean.dto.ReviewForm;
import ru.dryclean.exception.NotFoundException;
import ru.dryclean.model.Review;
import ru.dryclean.model.User;
import ru.dryclean.repository.ReviewRepository;

import java.util.List;

/**
 * Сервис отзывов: создание клиентом и модерация администратором.
 */
@Service
@Transactional
public class ReviewService {

    private final ReviewRepository reviews;

    public ReviewService(ReviewRepository reviews) {
        this.reviews = reviews;
    }

    /** Опубликованные отзывы для сайта. */
    @Transactional(readOnly = true)
    public List<ReviewDto> published() {
        return reviews.findByPublishedTrueOrderByCreatedAtDesc().stream().map(ReviewDto::from).toList();
    }

    /** Все отзывы для модерации. */
    @Transactional(readOnly = true)
    public List<ReviewDto> all() {
        return reviews.findAllByOrderByCreatedAtDesc().stream().map(ReviewDto::from).toList();
    }

    /** Создаёт отзыв клиента; публикуется после модерации. */
    public ReviewDto create(User client, ReviewForm form) {
        Review r = new Review();
        r.setClient(client);
        r.setRating(form.rating());
        r.setText(form.text().trim());
        r.setPublished(false);
        return ReviewDto.from(reviews.save(r));
    }

    /** Публикует или скрывает отзыв. */
    public ReviewDto setPublished(Long id, boolean published) {
        Review r = reviews.findById(id).orElseThrow(() -> new NotFoundException("Отзыв не найден"));
        r.setPublished(published);
        return ReviewDto.from(r);
    }

    /** Удаляет отзыв. */
    public void delete(Long id) {
        reviews.delete(reviews.findById(id).orElseThrow(() -> new NotFoundException("Отзыв не найден")));
    }
}
