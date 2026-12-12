package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.Branch;

/**
 * Репозиторий филиалов.
 */
public interface BranchRepository extends JpaRepository<Branch, Long> {
}
