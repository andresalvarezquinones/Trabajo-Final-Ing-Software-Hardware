package com.iot.services;

import org.springframework.stereotype.Service;

import com.iot.models.entities.RfidCard;
import com.iot.repositories.RfidCardRepository;

import lombok.RequiredArgsConstructor;

/**
 * Validates RFID cards against the registered card registry.
 *
 * <p>The firmware calls {@code POST /api/rfid/validate} with the scanned UID, and this service
 * checks whether the card exists in the database and is currently active.
 */
@Service
@RequiredArgsConstructor
public class RfidValidationService {

  private final RfidCardRepository rfidCardRepository;

  /**
   * Checks whether the given card UID belongs to an authorised and active card.
   *
   * @param uid the hardware UID of the scanned RFID card
   * @return a {@link RfidValidationResponse} indicating authorisation status and owner alias
   */
  public RfidValidationResponse validate(String uid) {
    return rfidCardRepository
        .findByUid(uid)
        .filter(RfidCard::isActive)
        .map(card -> new RfidValidationResponse(true, card.getDescription()))
        .orElse(new RfidValidationResponse(false, null));
  }
}
