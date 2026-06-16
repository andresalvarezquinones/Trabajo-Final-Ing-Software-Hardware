package com.iot.web;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iot.exceptions.BadRequestException;
import com.iot.models.enums.AccessMethod;
import com.iot.services.AccessFrequencyResponse;
import com.iot.services.AccessFrequencyService;
import com.iot.services.AnomalyDetectionService;
import com.iot.services.AnomalyScoreResponse;
import com.iot.services.PinLifespanResponse;
import com.iot.services.PinSecurityService;

import lombok.RequiredArgsConstructor;

/**
 * REST controller exposing the analytics endpoints for the dashboard.
 *
 * <p>All endpoints return the unified API envelope: {@code {"data": ...}}.
 */
@RestController
@RequestMapping("/api/analytics")
@RequiredArgsConstructor
public class AnalyticsController {

  private final AccessFrequencyService accessFrequencyService;
  private final AnomalyDetectionService anomalyDetectionService;
  private final PinSecurityService pinSecurityService;

  /**
   * Returns access frequency statistics with rolling average.
   *
   * <p>Example: {@code GET /api/analytics/access-frequency?window=1H&intervalMinutes=15}
   *
   * @param window the look-back window (1H, 6H, 24H)
   * @param intervalMinutes the bucket size in minutes (default 15)
   * @return 200 OK with the frequency analysis inside the data envelope
   */
  @GetMapping("/access-frequency")
  public ResponseEntity<Map<String, AccessFrequencyResponse>> getAccessFrequency(
      @RequestParam String window, @RequestParam(defaultValue = "15") int intervalMinutes) {

    if (intervalMinutes <= 0) {
      throw new BadRequestException("intervalMinutes must be greater than 0");
    }

    Instant since = parseWindow(window);
    AccessFrequencyResponse response = accessFrequencyService.analyze(since, intervalMinutes);
    return ResponseEntity.ok(Map.of("data", response));
  }

  /**
   * Returns the anomaly score for failed access attempts of the given method.
   *
   * <p>Example: {@code GET /api/analytics/failure-anomaly?windowMinutes=15&method=PIN}
   *
   * @param windowMinutes the analysis window in minutes (15, 30, or 60; default 15)
   * @param method the access method to analyse (PIN or RFID)
   * @return 200 OK with the anomaly score inside the data envelope
   */
  @GetMapping("/failure-anomaly")
  public ResponseEntity<Map<String, AnomalyScoreResponse>> getFailureAnomaly(
      @RequestParam(defaultValue = "15") int windowMinutes, @RequestParam String method) {

    if (windowMinutes != 15 && windowMinutes != 30 && windowMinutes != 60) {
      throw new BadRequestException("windowMinutes must be 15, 30, or 60");
    }

    AccessMethod accessMethod = parseMethod(method);
    AnomalyScoreResponse response = anomalyDetectionService.analyze(accessMethod, windowMinutes);
    return ResponseEntity.ok(Map.of("data", response));
  }

  /**
   * Returns the security health analysis of the current PIN credential.
   *
   * <p>Example: {@code GET /api/analytics/pin-security}
   *
   * @return 200 OK with the PIN security analysis inside the data envelope
   */
  @GetMapping("/pin-security")
  public ResponseEntity<Map<String, PinLifespanResponse>> getPinSecurity() {
    PinLifespanResponse response = pinSecurityService.analyze();
    return ResponseEntity.ok(Map.of("data", response));
  }

  /**
   * Converts a human-readable window string into an absolute cutoff instant. Maximum look-back is
   * 24 hours (1 day).
   *
   * @param window one of 1H, 6H, 24H
   * @return the instant representing "now minus window"
   * @throws BadRequestException if the window is not supported
   */
  private Instant parseWindow(String window) {
    Instant now = Instant.now();
    return switch (window.toUpperCase(Locale.ROOT)) {
      case "1H" -> now.minus(1, ChronoUnit.HOURS);
      case "6H" -> now.minus(6, ChronoUnit.HOURS);
      case "24H", "1D" -> now.minus(24, ChronoUnit.HOURS);
      default ->
          throw new BadRequestException("Invalid window: " + window + ". Supported: 1H, 6H, 24H");
    };
  }

  /**
   * Converts a method string into the corresponding {@link AccessMethod} enum.
   *
   * @param method the method string (PIN or RFID)
   * @return the corresponding AccessMethod enum value
   * @throws BadRequestException if the method is not supported
   */
  private AccessMethod parseMethod(String method) {
    try {
      return AccessMethod.valueOf(method.toUpperCase(Locale.ROOT));
    } catch (IllegalArgumentException e) {
      throw new BadRequestException("method must be PIN or RFID");
    }
  }
}
