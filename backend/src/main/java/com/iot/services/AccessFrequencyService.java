package com.iot.services;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import com.iot.models.entities.AccessEvent;
import com.iot.models.enums.AccessMethod;
import com.iot.repositories.AccessEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service that implements the access frequency rolling average algorithm.
 *
 * <p>Reads raw access events from PostgreSQL, groups them into fixed time buckets, computes
 * per-bucket counts, and applies a 3-interval rolling average to smooth trends.
 *
 * <p>Algorithm steps:
 *
 * <ol>
 *   <li>Fetch events from the database within the requested time window.
 *   <li>Round each event's timestamp down to the start of its bucket.
 *   <li>Accumulate counts (total, success, failure, PIN, RFID) per bucket.
 *   <li>Compute rolling average for each bucket using itself + the two previous buckets.
 *   <li>Build DTOs and return the response.
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class AccessFrequencyService {

  private final AccessEventRepository accessEventRepository;

  /**
   * Analyses access events within the given look-back window.
   *
   * @param since the earliest point in time to include (inclusive)
   * @param intervalMinutes the size of each bucket in minutes (e.g. 15)
   * @return a response containing the ordered list of interval data
   */
  public AccessFrequencyResponse analyze(Instant since, int intervalMinutes) {
    // Step 1: Load events from the database, oldest first.
    List<AccessEvent> events =
        accessEventRepository.findByCreatedAtGreaterThanEqualOrderByCreatedAtAsc(since);

    // Step 2: Group events into time buckets using a TreeMap to keep chronological order.
    Map<Instant, IntervalAccumulator> buckets = new TreeMap<>();

    for (AccessEvent event : events) {
      Instant bucketStart = roundDown(event.getCreatedAt(), intervalMinutes);
      buckets.computeIfAbsent(bucketStart, k -> new IntervalAccumulator(bucketStart)).add(event);
    }

    // Step 3: Convert accumulators into DTOs and compute rolling averages.
    List<IntervalData> intervals = new ArrayList<>();
    List<IntervalAccumulator> accumulators = new ArrayList<>(buckets.values());

    for (int i = 0; i < accumulators.size(); i++) {
      double rollingAverage = calculateRollingAverage(accumulators, i);
      intervals.add(accumulators.get(i).toData(rollingAverage));
    }

    // Step 4: Wrap the result.
    return new AccessFrequencyResponse(intervals);
  }

  /**
   * Rounds an instant down to the start of the nearest fixed interval.
   *
   * <p>Example: with intervalMinutes = 15, 14:08 becomes 14:00 and 14:22 becomes 14:15.
   *
   * @param instant the original timestamp
   * @param intervalMinutes the bucket size in minutes
   * @return the start of the bucket this instant belongs to
   */
  private Instant roundDown(Instant instant, int intervalMinutes) {
    long epochSeconds = instant.getEpochSecond();
    long intervalSeconds = intervalMinutes * 60L;
    long roundedSeconds = (epochSeconds / intervalSeconds) * intervalSeconds;
    return Instant.ofEpochSecond(roundedSeconds);
  }

  /**
   * Calculates the rolling average of totalCount across the current bucket and the two immediately
   * preceding buckets.
   *
   * <p>When fewer than 3 buckets exist (start of the series), averages only the available ones.
   * This prevents edge spikes while still following the recent trend.
   *
   * @param list the ordered list of bucket accumulators
   * @param index the position of the current bucket
   * @return the rolling average for the current bucket
   */
  private double calculateRollingAverage(List<IntervalAccumulator> list, int index) {
    int start = Math.max(0, index - 2);
    int count = 0;
    double sum = 0;

    for (int i = start; i <= index; i++) {
      sum += list.get(i).totalCount;
      count++;
    }

    return count > 0 ? sum / count : 0.0;
  }

  /**
   * Internal mutable accumulator that collects metrics for a single time bucket.
   *
   * <p>Exists only during the service method execution; converted to an immutable {@link
   * IntervalData} before leaving the service boundary.
   */
  private static class IntervalAccumulator {
    private final Instant bucketStart;
    int totalCount = 0;
    int successCount = 0;
    int pinCount = 0;
    int rfidCount = 0;

    IntervalAccumulator(Instant bucketStart) {
      this.bucketStart = bucketStart;
    }

    /** Adds a single event to this bucket, updating all counters. */
    void add(AccessEvent event) {
      totalCount++;
      if (event.isSuccess()) {
        successCount++;
      }
      if (event.getMethod() == AccessMethod.PIN) {
        pinCount++;
      }
      if (event.getMethod() == AccessMethod.RFID) {
        rfidCount++;
      }
    }

    /**
     * Produces the final immutable DTO for this bucket.
     *
     * @param rollingAverage the pre-computed 3-bucket moving average
     * @return a populated IntervalData ready for serialisation
     */
    IntervalData toData(double rollingAverage) {
      double successRate = totalCount > 0 ? (double) successCount / totalCount : 0.0;

      DateTimeFormatter formatter =
          DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneId.of("UTC"));

      return IntervalData.builder()
          .intervalStart(formatter.format(bucketStart))
          .totalCount(totalCount)
          .successCount(successCount)
          .failureCount(totalCount - successCount)
          .pinCount(pinCount)
          .rfidCount(rfidCount)
          .rollingAverage(Math.round(rollingAverage * 100.0) / 100.0)
          .successRate(Math.round(successRate * 100.0) / 100.0)
          .build();
    }
  }
}
