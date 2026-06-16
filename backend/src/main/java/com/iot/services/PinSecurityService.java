package com.iot.services;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;

import com.iot.models.entities.PinCredential;
import com.iot.repositories.AccessEventRepository;
import com.iot.repositories.PinCredentialRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service that analyses the security health of the current PIN credential.
 *
 * <p>Reads the active PIN from PostgreSQL, calculates its age, compares it against historical
 * lifespan patterns, counts successful accesses since the last change, and classifies the security
 * status in Spanish.
 *
 * <p>Algorithm steps:
 *
 * <ol>
 *   <li>Fetch the active PIN credential.
 *   <li>Calculate days since last change from updatedAt.
 *   <li>Calculate average lifespan of historical inactive PINs.
 *   <li>Count total PIN changes (total records - 1).
 *   <li>Count successful access events since the last PIN change.
 *   <li>Classify status and generate Spanish recommendation.
 *   <li>Build the response.
 * </ol>
 */
@Service
@RequiredArgsConstructor
public class PinSecurityService {

  private final PinCredentialRepository pinCredentialRepository;
  private final AccessEventRepository accessEventRepository;

  /**
   * Analyses the security health of the currently active PIN.
   *
   * @return the PIN lifespan analysis with classification and recommendation
   * @throws NoSuchElementException if no active PIN is configured
   */
  public PinLifespanResponse analyze() {
    // Step 1: Fetch active PIN
    PinCredential activePin =
        pinCredentialRepository
            .findByActive(true)
            .orElseThrow(() -> new NoSuchElementException("No active PIN configured"));

    // Step 2: Calculate days since change
    Instant now = Instant.now();
    long daysSinceChange = Duration.between(activePin.getUpdatedAt(), now).toDays();

    // Step 3: Average lifespan of historical PINs
    List<PinCredential> inactivePins = pinCredentialRepository.findInactivePins();
    double averageLifespanDays = calculateAverageLifespan(inactivePins);

    // Step 4: Total PIN changes
    long totalRecords = pinCredentialRepository.count();
    int totalPinChanges = (int) totalRecords - 1;
    if (totalPinChanges < 0) {
      totalPinChanges = 0;
    }

    // Step 5: Successful accesses since last change
    long accessCount = accessEventRepository.countSuccessesSince(activePin.getUpdatedAt());

    // Step 6: Classify and build response
    return buildResponse(
        activePin, (int) daysSinceChange, averageLifespanDays, totalPinChanges, (int) accessCount);
  }

  private PinLifespanResponse buildResponse(
      PinCredential activePin,
      int daysSinceChange,
      double averageLifespanDays,
      int totalPinChanges,
      int accessCountSinceChange) {

    String status;
    String recommendation;

    if (daysSinceChange <= 15) {
      status = "Seguro";
      recommendation = "PIN saludable";
    } else if (daysSinceChange <= 30) {
      status = "Advertencia";
      recommendation = "Cambiar PIN recomendado";
    } else {
      status = "Crítico";
      recommendation = "Cambio de PIN obligatorio";
    }

    DateTimeFormatter formatter =
        DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'").withZone(ZoneId.of("UTC"));

    Instant nextChangeDate = activePin.getUpdatedAt().plus(Duration.ofDays(30));

    return PinLifespanResponse.builder()
        .currentPin(activePin.getPin())
        .daysSinceChange(daysSinceChange)
        .averageLifespanDays(Math.round(averageLifespanDays * 100.0) / 100.0)
        .totalPinChanges(totalPinChanges)
        .accessCountSinceChange(accessCountSinceChange)
        .status(status)
        .recommendation(recommendation)
        .nextChangeDate(formatter.format(nextChangeDate))
        .build();
  }

  private double calculateAverageLifespan(List<PinCredential> inactivePins) {
    if (inactivePins == null || inactivePins.isEmpty()) {
      return 0.0;
    }
    double totalDays = 0;
    for (PinCredential pin : inactivePins) {
      long days = Duration.between(pin.getCreatedAt(), pin.getUpdatedAt()).toDays();
      totalDays += days;
    }
    return totalDays / inactivePins.size();
  }
}
