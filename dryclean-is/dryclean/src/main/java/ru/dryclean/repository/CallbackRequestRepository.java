package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.CallbackRequest;

import java.util.List;

/**
 * Репозиторий заявок на обратный звонок.
 */
public interface CallbackRequestRepository extends JpaRepository<CallbackRequest, Long> {

    /** Все заявки: сначала необработанные, затем по дате. */
    List<CallbackRequest> findAllByOrderByHandledAscCreatedAtDesc();
}
