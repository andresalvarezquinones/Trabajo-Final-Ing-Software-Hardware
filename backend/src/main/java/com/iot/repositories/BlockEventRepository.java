package com.iot.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.BlockEvent;

/**
 * Data access layer for {@link BlockEvent} persistence.
 *
 * <p>Used by {@link com.iot.services.BlockService} to create, close, and query block events.
 */
@Repository
public interface BlockEventRepository extends JpaRepository<BlockEvent, Integer> {

  /** Returns the currently active block, if any. */
  Optional<BlockEvent> findByActiveTrue();
}
