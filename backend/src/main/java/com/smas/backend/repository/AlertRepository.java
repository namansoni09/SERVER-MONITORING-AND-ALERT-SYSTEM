package com.smas.backend.repository;

import com.smas.backend.model.Alert;
import com.smas.backend.model.AlertStatus;
import com.smas.backend.model.MetricType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

/**
 * Spring Data JPA repository for {@link Alert} entities.
 */
public interface AlertRepository extends JpaRepository<Alert, Long> {

    Optional<Alert> findFirstByServer_IdAndMetricTypeAndStatusOrderByCreatedAtDesc(
            Long serverId, MetricType metricType, AlertStatus status);

    @Query("SELECT a FROM Alert a JOIN FETCH a.server WHERE a.status = :status ORDER BY a.createdAt DESC")
    List<Alert> findByStatusWithServerOrderByCreatedAtDesc(AlertStatus status);

    @Query("SELECT a FROM Alert a JOIN FETCH a.server ORDER BY a.createdAt DESC")
    List<Alert> findAllWithServerOrderByCreatedAtDesc();

    long countByStatus(AlertStatus status);
}
