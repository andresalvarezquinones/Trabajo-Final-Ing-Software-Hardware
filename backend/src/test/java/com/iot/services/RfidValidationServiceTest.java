package com.iot.services;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.RfidCard;
import com.iot.repositories.RfidCardRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RfidValidationServiceTest {

  @Mock private RfidCardRepository rfidCardRepository;

  @InjectMocks private RfidValidationService rfidValidationService;

  // ─── Card found and active ─────────────────────────────────────────────────

  @Test
  void validate_returnsAuthorizedTrueWhenCardExistsAndActive() {
    RfidCard card =
        RfidCard.builder().uid("A1B2C3D4").description("Juan Pérez").active(true).build();

    when(rfidCardRepository.findByUid("A1B2C3D4")).thenReturn(Optional.of(card));

    RfidValidationResponse result = rfidValidationService.validate("A1B2C3D4");

    assertTrue(result.authorized());
    assertEquals("Juan Pérez", result.cardDescription());
  }

  // ─── Card found but inactive ───────────────────────────────────────────────

  @Test
  void validate_returnsAuthorizedFalseWhenCardIsInactive() {
    RfidCard card =
        RfidCard.builder().uid("A1B2C3D4").description("Juan Pérez").active(false).build();

    when(rfidCardRepository.findByUid("A1B2C3D4")).thenReturn(Optional.of(card));

    RfidValidationResponse result = rfidValidationService.validate("A1B2C3D4");

    assertFalse(result.authorized());
    assertNull(result.cardDescription());
  }

  // ─── Card not found ────────────────────────────────────────────────────────

  @Test
  void validate_returnsAuthorizedFalseWhenCardNotFound() {
    when(rfidCardRepository.findByUid("UNKNOWN")).thenReturn(Optional.empty());

    RfidValidationResponse result = rfidValidationService.validate("UNKNOWN");

    assertFalse(result.authorized());
    assertNull(result.cardDescription());
  }
}
