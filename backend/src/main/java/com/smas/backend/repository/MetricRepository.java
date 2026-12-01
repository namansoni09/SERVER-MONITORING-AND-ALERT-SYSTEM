package com.smas.backend.repository;

import com.smas.backend.model.Metric;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Metric} time-series snapshots.
 */
public interface MetricRepository extends JpaRepository<Metric, Long> {

    Optional<Metric> findTopByServer_IdOrderByRecordedAtDesc(Long serverId);

    List<Metric> findByServer_IdOrderByRecordedAtDesc(Long serverId, Pageable pageable);
}
