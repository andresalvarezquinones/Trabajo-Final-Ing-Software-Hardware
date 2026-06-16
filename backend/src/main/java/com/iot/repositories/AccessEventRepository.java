package com.iot.repositories;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.AccessEvent;
import com.iot.models.enums.AccessMethod;

/**
 * Data access layer for {@link AccessEvent} persistence. Provides automatic CRUD via {@link
 * JpaRepository} and a descending-time lookup used by the audit endpoint and the backoff poll in
 * the firmware.
 */
@Repository
public interface AccessEventRepository extends JpaRepository<AccessEvent, Integer> {

  /** Returns all events newest-first. Used by ST-008 audit log and firmware sync. */
  List<AccessEvent> findAllByOrderByCreatedAtDesc();

  /** Returns a page of events with the given success flag, newest-first. */
  Page<AccessEvent> findBySuccess(boolean success, Pageable pageable);

  /**
   * Returns all access events whose timestamp is greater than or equal to the given instant,
   * ordered chronologically (oldest first).
   *
   * <p>Spring Data JPA auto-generates the SQL: {@code SELECT * FROM access_events WHERE created_at
   * >= ? ORDER BY created_at ASC}.
   *
   * @param since the cutoff point in time (inclusive)
   * @return events in chronological order
   */
  List<AccessEvent> findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(Instant since);

  /**
   * Counts failed access events for the given method within the time window.
   *
   * <p>Used by the anomaly detection algorithm to calculate the current interval.
   *
   * @param method the access method to filter (PIN or RFID)
   * @param since the earliest point in time to include (inclusive)
   * @return the number of failed events for the given method
   */
  @Query(
      "SELECT COUNT(e) FROM AccessEvent e WHERE e.success = false AND e.method = :method AND e.createdAt >= :since")
  long countFailuresByMethodSince(
      @Param("method") AccessMethod method, @Param("since") Instant since);

  /**
   * Returns historical failure counts grouped by fixed intervals for the given method.
   *
   * <p>Each row is the count of failures in one interval of {@code intervalSeconds} seconds. Used
   * by the anomaly detection algorithm to compute mean and standard deviation.
   *
   * <p>Native query because JPQL does not support grouping by time buckets.
   *
   * @param method the access method name to filter (PIN or RFID)
   * @param since the earliest point in time to include (inclusive)
   * @param intervalSeconds the interval size in seconds
   * @return list of failure counts per interval
   */
  @Query(
      value =
          """
      SELECT COUNT(*) as cnt
      FROM access_events
      WHERE success = false AND method = CAST(:method AS VARCHAR) AND created_at >= :since
      GROUP BY (EXTRACT(EPOCH FROM created_at)::int / :intervalSeconds)
      ORDER BY cnt
      """,
      nativeQuery = true)
  List<Long> countFailuresByMethodInIntervals(
      @Param("method") String method,
      @Param("since") Instant since,
      @Param("intervalSeconds") int intervalSeconds);

  /**
   * Counts successful access events since the given instant.
   *
   * <p>Used by the PIN security service to calculate how many successful accesses occurred since
   * the last PIN change.
   *
   * @param since the earliest point in time to include (inclusive)
   * @return the number of successful access events
   */
  @Query("SELECT COUNT(e) FROM AccessEvent e WHERE e.success = true AND e.createdAt >= :since")
  long countSuccessesSince(@Param("since") Instant since);
}
