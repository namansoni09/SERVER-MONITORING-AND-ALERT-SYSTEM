package com.smas.backend.repository;

import com.smas.backend.model.Server;
import com.smas.backend.model.ServerStatus;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for {@link Server} entities.
 */
public interface ServerRepository extends JpaRepository<Server, Long> {

    Optional<Server> findByName(String name);

    List<Server> findByStatus(ServerStatus status);

    List<Server> findByStatusAndLastSeenBefore(ServerStatus status, Instant cutoff);

    long countByStatus(ServerStatus status);
}
