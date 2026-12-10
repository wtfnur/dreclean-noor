package ru.dryclean.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dryclean.model.Fabric;

/**
 * Репозиторий справочника тканей.
 */
public interface FabricRepository extends JpaRepository<Fabric, Long> {
}
