package com.iot.services;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.stereotype.Service;

import com.iot.models.enums.AccessMethod;
import com.iot.repositories.AccessEventRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service that implements the failure anomaly detection algorithm using Z-Score.
 *
 * <p>Reads failed access events from PostgreSQL, filters by method (PIN or RFID), compares the
 * current interval against the historical pattern of the last 7 days, and classifies the result in
 * Spanish.
 *
 * <p>Algorithm steps:
 *
 * <ol>
 *   <li>Count failures for the given method in the current interval.
 *   <li>Fetch historical failure counts per interval for the last 7 days.
 *   <li>Calculate mean (μ) and standard deviation (σ) of the historical counts.
 *   <li>Calculate Z-Score = (x - μ) / σ.
 *   <li>Classify and build the response with Spanish recommendations.
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class AnomalyDetectionService {

  private final AccessEventRepository accessEventRepository;

  /**
   * Analyses failed access events for the given method and window.
   *
   * @param method the access method to analyse (PIN or RFID)
   * @param windowMinutes the size of the analysis window in minutes
   * @return the anomaly score with classification and recommendation
   */
  public AnomalyScoreResponse analyze(AccessMethod method, int windowMinutes) {
    // Step 1: Current interval failures
    Instant now = Instant.now();
    Instant windowStart = now.minus(windowMinutes, ChronoUnit.MINUTES);
    long currentFailures = accessEventRepository.countFailuresByMethodSince(method, windowStart);

    // Step 2: Historical data (last 7 days)
    Instant historyStart = now.minus(7, ChronoUnit.DAYS);
    int intervalSeconds = windowMinutes * 60;
    List<Long> historicalCounts =
        accessEventRepository.countFailuresByMethodInIntervals(
            method.name(), historyStart, intervalSeconds);

    // Step 3: Calculate mean and standard deviation
    double mean = calculateMean(historicalCounts);
    double stdDev = calculateStdDev(historicalCounts, mean);

    // Step 4: Calculate Z-Score (signed — positive = more failures than normal)
    double score = 0.0;
    if (historicalCounts.size() >= 3) {
      if (stdDev > 1e-9) {
        score = (currentFailures - mean) / stdDev;
      } else if (currentFailures > mean) {
        // Historical pattern is perfectly constant (stdDev ≈ 0) but current is higher
        score = 99.0;
      }
    } else if (currentFailures > 0) {
      // No historical data but there are failures → flag as anomaly
      score = 99.0;
    }

    // Step 5: Classify and build response
    return buildResponse(method, currentFailures, score, mean, stdDev);
  }

  private double calculateMean(List<Long> counts) {
    if (counts.isEmpty()) {
      return 0.0;
    }
    return counts.stream().mapToDouble(Long::doubleValue).average().orElse(0.0);
  }

  private double calculateStdDev(List<Long> counts, double mean) {
    if (counts.size() < 2) {
      return 0.0;
    }
    double variance = counts.stream().mapToDouble(c -> Math.pow(c - mean, 2)).average().orElse(0.0);
    return Math.sqrt(variance);
  }

  private AnomalyScoreResponse buildResponse(
      AccessMethod method, long currentFailures, double score, double mean, double stdDev) {

    String methodName = method.name();
    double roundedScore = Math.round(score * 100.0) / 100.0;
    double roundedMean = Math.round(mean * 100.0) / 100.0;
    double roundedStdDev = Math.round(stdDev * 100.0) / 100.0;

    String classification;
    String recommendation;
    boolean isAnomaly;

    if (roundedScore <= 2.0) {
      classification = "Normal";
      isAnomaly = false;
      recommendation = "Patrón de accesos " + methodName + " normal";
    } else if (roundedScore <= 2.5) {
      classification = "Sospechoso";
      isAnomaly = false;
      recommendation = "Revisar actividad inusual en " + methodName;
    } else {
      classification = "Anomalía";
      isAnomaly = true;
      recommendation =
          methodName.equals("PIN")
              ? "Alerta: posible ataque de fuerza bruta en PIN"
              : "Alerta: posible intento de clonado de tarjetas RFID";
    }

    return AnomalyScoreResponse.builder()
        .method(methodName)
        .score(roundedScore)
        .isAnomaly(isAnomaly)
        .threshold(2.5)
        .classification(classification)
        .currentIntervalFailures((int) currentFailures)
        .historicalMean(roundedMean)
        .historicalStdDev(roundedStdDev)
        .recommendation(recommendation)
        .build();
  }
}
