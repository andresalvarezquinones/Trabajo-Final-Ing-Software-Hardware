package com.iot.services;

import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.AccessEvent;
import com.iot.models.enums.AccessMethod;
import com.iot.repositories.AccessEventRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessFrequencyServiceTest {

  @Mock private AccessEventRepository accessEventRepository;

  @InjectMocks private AccessFrequencyService accessFrequencyService;

  // ─── Helper: create an event at a specific time ──────────────────────────

  private AccessEvent eventAt(Instant instant, AccessMethod method, boolean success) {
    return AccessEvent.builder().method(method).success(success).createdAt(instant).build();
  }

  // ─── Test 1: empty events list ───────────────────────────────────────────

  @Test
  void testEmptyEvents() {
    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(List.of());

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T13:00:00Z"), 15);

    assertTrue(result.getIntervals().isEmpty(), "no events should return empty intervals");
  }

  // ─── Test 2: single event ─────────────────────────────────────────────────

  @Test
  void testSingleEvent() {
    AccessEvent event = eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true);

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(List.of(event));

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    assertEquals(1, result.getIntervals().size());
    IntervalData interval = result.getIntervals().get(0);
    assertEquals("2026-06-15T14:00:00Z", interval.getIntervalStart());
    assertEquals(1, interval.getTotalCount());
    assertEquals(1, interval.getSuccessCount());
    assertEquals(0, interval.getFailureCount());
    assertEquals(1.0, interval.getRollingAverage());
    assertEquals(1.0, interval.getSuccessRate());
  }

  // ─── Test 3: multiple events in one bucket ─────────────────────────────────

  @Test
  void testMultipleEventsInOneBucket() {
    List<AccessEvent> events =
        List.of(
            eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:08:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:12:00Z"), AccessMethod.RFID, false));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    assertEquals(1, result.getIntervals().size());
    IntervalData interval = result.getIntervals().get(0);
    assertEquals(3, interval.getTotalCount());
    assertEquals(2, interval.getSuccessCount());
    assertEquals(1, interval.getFailureCount());
    assertEquals(3.0, interval.getRollingAverage());
    assertEquals(0.67, interval.getSuccessRate(), 0.01);
  }

  // ─── Test 4: multiple buckets ───────────────────────────────────────────────

  @Test
  void testMultipleBuckets() {
    List<AccessEvent> events =
        List.of(
            eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:08:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:18:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:22:00Z"), AccessMethod.PIN, true));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    assertEquals(2, result.getIntervals().size());

    // First bucket: 14:00-14:15, 2 events
    IntervalData first = result.getIntervals().get(0);
    assertEquals("2026-06-15T14:00:00Z", first.getIntervalStart());
    assertEquals(2, first.getTotalCount());
    assertEquals(2.0, first.getRollingAverage()); // only 1 bucket available

    // Second bucket: 14:15-14:30, 2 events
    IntervalData second = result.getIntervals().get(1);
    assertEquals("2026-06-15T14:15:00Z", second.getIntervalStart());
    assertEquals(2, second.getTotalCount());
    assertEquals(2.0, second.getRollingAverage()); // (2 + 2) / 2
  }

  // ─── Test 5: success rate calculation ─────────────────────────────────────

  @Test
  void testSuccessRateCalculation() {
    List<AccessEvent> events =
        List.of(
            eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:08:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:12:00Z"), AccessMethod.PIN, false));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    IntervalData interval = result.getIntervals().get(0);
    assertEquals(3, interval.getTotalCount());
    assertEquals(2, interval.getSuccessCount());
    assertEquals(0.67, interval.getSuccessRate(), 0.01);
  }

  // ─── Test 6: mixed methods ─────────────────────────────────────────────────

  @Test
  void testMixedMethods() {
    List<AccessEvent> events =
        List.of(
            eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:08:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:12:00Z"), AccessMethod.RFID, true));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    IntervalData interval = result.getIntervals().get(0);
    assertEquals(2, interval.getPinCount());
    assertEquals(1, interval.getRfidCount());
  }

  // ─── Test 7: rolling average first bucket ───────────────────────────────────

  @Test
  void testRollingAverageFirstBucket() {
    List<AccessEvent> events =
        List.of(eventAt(Instant.parse("2026-06-15T14:05:00Z"), AccessMethod.PIN, true));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    IntervalData interval = result.getIntervals().get(0);
    assertEquals(1.0, interval.getRollingAverage()); // only 1 bucket, average = itself
  }

  // ─── Test 8: rolling average third bucket ──────────────────────────────────

  @Test
  void testRollingAverageThirdBucket() {
    List<AccessEvent> events =
        List.of(
            eventAt(Instant.parse("2026-06-15T14:02:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:04:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:18:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:20:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:22:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:35:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:36:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:38:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:48:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:50:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:52:00Z"), AccessMethod.PIN, true),
            eventAt(Instant.parse("2026-06-15T14:54:00Z"), AccessMethod.PIN, true));

    when(accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(any()))
        .thenReturn(events);

    AccessFrequencyResponse result =
        accessFrequencyService.analyze(Instant.parse("2026-06-15T14:00:00Z"), 15);

    assertEquals(4, result.getIntervals().size());

    // Bucket 14:00: 2 events
    assertEquals(2, result.getIntervals().get(0).getTotalCount());
    assertEquals(2.0, result.getIntervals().get(0).getRollingAverage());

    // Bucket 14:15: 3 events
    assertEquals(3, result.getIntervals().get(1).getTotalCount());
    assertEquals(2.5, result.getIntervals().get(1).getRollingAverage()); // (2 + 3) / 2

    // Bucket 14:30: 3 events
    assertEquals(3, result.getIntervals().get(2).getTotalCount());
    assertEquals(2.67, result.getIntervals().get(2).getRollingAverage(), 0.01); // (2 + 3 + 3) / 3

    // Bucket 14:45: 4 events
    assertEquals(4, result.getIntervals().get(3).getTotalCount());
    assertEquals(3.33, result.getIntervals().get(3).getRollingAverage(), 0.01); // (3 + 3 + 4) / 3
  }
}
