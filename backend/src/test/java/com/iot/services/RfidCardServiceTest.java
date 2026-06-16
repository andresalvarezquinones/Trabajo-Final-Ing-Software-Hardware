package com.iot.services;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import com.iot.exceptions.DuplicateUidException;
import com.iot.exceptions.NotFoundException;
import com.iot.models.entities.RfidCard;
import com.iot.repositories.RfidCardRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RfidCardServiceTest {

  @Mock private RfidCardRepository rfidCardRepository;

  @InjectMocks private RfidCardService rfidCardService;

  private final Instant now = Instant.parse("2026-06-14T12:00:00Z");

  private final RfidCard sampleCard =
      RfidCard.builder()
          .uid("A1B2C3D4")
          .description("Juan Pérez")
          .active(true)
          .createdAt(now)
          .updatedAt(now)
          .build();

  // ─── GET /api/rfid/cards ──────────────────────────────────────────────────

  @Test
  void getCards_returnsPaginatedList() {
    PageRequest pageable = PageRequest.of(0, 20);
    Page<RfidCard> page = new PageImpl<>(List.of(sampleCard), pageable, 1);
    when(rfidCardRepository.findAll(pageable)).thenReturn(page);

    Page<RfidCardResponse> result = rfidCardService.getCards(pageable);

    assertEquals(1, result.getTotalElements());
    assertEquals("A1B2C3D4", result.getContent().getFirst().uid());
    assertEquals("Juan Pérez", result.getContent().getFirst().description());
    assertTrue(result.getContent().getFirst().active());
  }

  @Test
  void getCards_returnsEmptyPageWhenNoCards() {
    PageRequest pageable = PageRequest.of(0, 20);
    when(rfidCardRepository.findAll(pageable)).thenReturn(Page.empty());

    Page<RfidCardResponse> result = rfidCardService.getCards(pageable);

    assertEquals(0, result.getTotalElements());
  }

  // ─── POST /api/rfid/cards ─────────────────────────────────────────────────

  @Test
  void createCard_createsAndReturnsCard() {
    when(rfidCardRepository.existsById("A1B2C3D4")).thenReturn(false);
    when(rfidCardRepository.save(any())).thenReturn(sampleCard);

    RfidCardResponse result = rfidCardService.createCard("A1B2C3D4", "Juan Pérez");

    assertEquals("A1B2C3D4", result.uid());
    assertEquals("Juan Pérez", result.description());
    assertTrue(result.active());
    verify(rfidCardRepository).save(any());
  }

  @Test
  void createCard_throwsDuplicateUidExceptionWhenUidExists() {
    when(rfidCardRepository.existsById("A1B2C3D4")).thenReturn(true);

    assertThrows(
        DuplicateUidException.class, () -> rfidCardService.createCard("A1B2C3D4", "Juan Pérez"));
  }

  // ─── DELETE /api/rfid/cards/{uid} ─────────────────────────────────────────

  @Test
  void deactivateCard_setsActiveToFalse() {
    RfidCard activeCard =
        RfidCard.builder()
            .uid("A1B2C3D4")
            .description("Juan Pérez")
            .active(true)
            .createdAt(now)
            .updatedAt(now)
            .build();

    RfidCard inactiveCard =
        RfidCard.builder()
            .uid("A1B2C3D4")
            .description("Juan Pérez")
            .active(false)
            .createdAt(now)
            .updatedAt(now)
            .build();

    when(rfidCardRepository.findByUid("A1B2C3D4")).thenReturn(Optional.of(activeCard));
    when(rfidCardRepository.save(any())).thenReturn(inactiveCard);

    RfidCardResponse result = rfidCardService.deactivateCard("A1B2C3D4");

    assertFalse(result.active());
    assertEquals("A1B2C3D4", result.uid());
  }

  @Test
  void deactivateCard_throwsNotFoundExceptionWhenUidNotFound() {
    when(rfidCardRepository.findByUid("UNKNOWN")).thenReturn(Optional.empty());

    assertThrows(NotFoundException.class, () -> rfidCardService.deactivateCard("UNKNOWN"));
  }
}
