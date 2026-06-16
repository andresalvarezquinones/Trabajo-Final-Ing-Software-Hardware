package com.iot.repositories;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.AlarmEvent;
import com.iot.models.enums.AlarmCause;

/**
 * Data access layer for {@link AlarmEvent} persistence. Provides automatic CRUD via {@link
 * JpaRepository} and a cause-based lookup used by the alarm list endpoint.
 */
@Repository
public interface AlarmEventRepository extends JpaRepository<AlarmEvent, Integer> {

  /** Returns a page of alarm events filtered by the given cause, ordered by default. */
  Page<AlarmEvent> findByCause(AlarmCause cause, Pageable pageable);

  /** Returns the most recent active alarm, if any. */
  Optional<AlarmEvent> findTopByActiveTrueOrderByTriggeredAtDesc();
}
