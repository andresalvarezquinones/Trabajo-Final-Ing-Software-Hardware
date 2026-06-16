package com.iot.services;

import java.util.NoSuchElementException;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.UnprocessableEntityException;
import com.iot.models.entities.AccessEvent;
import com.iot.models.entities.PinCredential;
import com.iot.models.enums.AccessMethod;
import com.iot.models.enums.AlarmCause;
import com.iot.repositories.AccessEventRepository;
import com.iot.repositories.PinCredentialRepository;

import lombok.RequiredArgsConstructor;

/**
 * Active PIN retrieval, change management, and access-event persistence. The firmware validates
 * PINs locally — PinService manages the records and credentials.
 */
@Service
@RequiredArgsConstructor
public class PinService {

  private final PinCredentialRepository pinCredentialRepository;
  private final AccessEventRepository accessEventRepository;
  private final AlarmEventService alarmEventService;
  private final BlockService blockService;

  /** Returns the active PIN + timestamp, or empty if none configured. */
  public Optional<PinCurrentResponse> getActivePin() {
    return pinCredentialRepository
        .findByActive(true)
        .map(cred -> new PinCurrentResponse(cred.getPin(), cred.getUpdatedAt()));
  }

  /**
   * Persists a firmware access report. Server-side timestamp — does NOT re-validate.
   *
   * @param method PIN or RFID
   * @param success granted or denied
   * @param cause required if denied: INVALID_PIN, BLOCKED, TIMEOUT, SYSTEM_ERROR
   */
  @Transactional
  public AccessEventResponse recordAccessEvent(AccessMethod method, boolean success, String cause) {
    AccessEvent event =
        AccessEvent.builder().method(method).success(success).cause(success ? null : cause).build();

    AccessEvent saved = accessEventRepository.save(event);

    // Alarm-triggering causes: translate access-event cause to alarm cause
    if (!success && cause != null) {
      if ("BLOCKED".equals(cause)) {
        alarmEventService.createAlarm(AlarmCause.BRUTE_FORCE, method.name());
        blockService.createBlock("BLOCKED", 15); // 15-minute block, matches firmware default
      } else if ("DOOR_FORCED".equals(cause)) {
        alarmEventService.createAlarm(AlarmCause.DOOR_FORCED, method.name());
      }
    }

    return new AccessEventResponse(saved.getId(), saved.getCreatedAt());
  }

  /**
   * Changes the active PIN after validating old PIN, format, and confirmation.
   *
   * @param oldPin current active PIN
   * @param newPin new 4-digit PIN
   * @param confirmPin must match {@code newPin}
   * @return response with the timestamp of the new credential
   * @throws NoSuchElementException if no active PIN is configured
   * @throws BadRequestException if format or confirmation is invalid
   * @throws UnprocessableEntityException if old PIN does not match
   */
  @Transactional
  public PinChangeResponse changePin(String oldPin, String newPin, String confirmPin) {
    if (newPin == null || !newPin.matches("\\d{4}")) {
      throw new BadRequestException("newPin must be exactly 4 digits");
    }
    if (!newPin.equals(confirmPin)) {
      throw new BadRequestException("confirmPin must match newPin");
    }

    PinCredential active =
        pinCredentialRepository
            .findByActive(true)
            .orElseThrow(() -> new NoSuchElementException("No active PIN configured"));

    if (!active.getPin().equals(oldPin)) {
      throw new UnprocessableEntityException("The provided old PIN does not match the current PIN");
    }

    active.setActive(false);
    pinCredentialRepository.save(active);

    PinCredential newCredential = PinCredential.builder().pin(newPin).active(true).build();
    PinCredential saved = pinCredentialRepository.save(newCredential);

    return new PinChangeResponse(saved.getUpdatedAt());
  }
}
