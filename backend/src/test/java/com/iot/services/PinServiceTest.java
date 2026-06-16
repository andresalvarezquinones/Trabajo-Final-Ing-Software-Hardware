package com.iot.services;

import java.time.Instant;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.UnprocessableEntityException;
import com.iot.models.entities.AccessEvent;
import com.iot.models.entities.PinCredential;
import com.iot.models.enums.AccessMethod;
import com.iot.models.enums.AlarmCause;
import com.iot.repositories.AccessEventRepository;
import com.iot.repositories.PinCredentialRepository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PinServiceTest {

  @Mock private PinCredentialRepository pinCredentialRepository;
  @Mock private AccessEventRepository accessEventRepository;
  @Mock private AlarmEventService alarmEventService;
  @Mock private BlockService blockService;

  @InjectMocks private PinService pinService;

  // ─── getActivePin ─────────────────────────────────────────────────────────

  @Test
  void getActivePin_returnsPinWhenExists() {
    PinCredential cred = new PinCredential();
    cred.setPin("1234");
    cred.setUpdatedAt(Instant.parse("2026-06-03T12:00:00Z"));

    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(cred));

    Optional<PinCurrentResponse> result = pinService.getActivePin();

    assertTrue(result.isPresent());
    assertEquals("1234", result.get().pin());
    assertEquals(Instant.parse("2026-06-03T12:00:00Z"), result.get().updatedAt());
  }

  @Test
  void getActivePin_returnsEmptyWhenNone() {
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.empty());

    Optional<PinCurrentResponse> result = pinService.getActivePin();

    assertTrue(result.isEmpty());
  }

  // ─── recordAccessEvent ────────────────────────────────────────────────────

  @Test
  void recordAccessEvent_savesEventWithCorrectFields() {
    AccessEvent saved =
        AccessEvent.builder()
            .id(1)
            .method(AccessMethod.PIN)
            .success(false)
            .cause("INVALID_PIN")
            .createdAt(Instant.parse("2026-06-03T12:00:00Z"))
            .build();

    when(accessEventRepository.save(any(AccessEvent.class))).thenReturn(saved);

    AccessEventResponse response =
        pinService.recordAccessEvent(AccessMethod.PIN, false, "INVALID_PIN");

    assertEquals(1, response.eventId());
    assertEquals(Instant.parse("2026-06-03T12:00:00Z"), response.receivedAt());
  }

  @Test
  void recordAccessEvent_setsCauseNullWhenSuccessTrue() {
    when(accessEventRepository.save(any(AccessEvent.class)))
        .thenAnswer(
            invocation -> {
              AccessEvent event = invocation.getArgument(0);
              event.setId(2);
              event.setCreatedAt(Instant.parse("2026-06-03T12:01:00Z"));
              return event;
            });

    AccessEventResponse response = pinService.recordAccessEvent(AccessMethod.PIN, true, null);

    ArgumentCaptor<AccessEvent> captor = ArgumentCaptor.forClass(AccessEvent.class);
    verify(accessEventRepository).save(captor.capture());

    AccessEvent captured = captor.getValue();
    assertNull(captured.getCause(), "cause must be null when success is true");
    assertEquals(AccessMethod.PIN, captured.getMethod());
    assertTrue(captured.isSuccess());
    assertEquals(2, response.eventId());
  }

  @Test
  void recordAccessEvent_ignoresFirmwareTimestamp() {
    when(accessEventRepository.save(any(AccessEvent.class)))
        .thenReturn(
            AccessEvent.builder()
                .id(3)
                .method(AccessMethod.RFID)
                .success(false)
                .cause("BLOCKED")
                .createdAt(Instant.parse("2026-06-03T12:02:00Z"))
                .build());

    AccessEventResponse response =
        pinService.recordAccessEvent(AccessMethod.RFID, false, "BLOCKED");

    verify(blockService).createBlock("BLOCKED", 15);

    ArgumentCaptor<AccessEvent> captor = ArgumentCaptor.forClass(AccessEvent.class);
    verify(accessEventRepository).save(captor.capture());

    AccessEvent captured = captor.getValue();
    assertNull(
        captured.getCreatedAt(),
        "createdAt must be null before save — timestamp is server-side via @CreationTimestamp");
    assertEquals(3, response.eventId());
    assertEquals(Instant.parse("2026-06-03T12:02:00Z"), response.receivedAt());
  }

  @Test
  void recordAccessEvent_blockedCreatesBruteForceAlarm() {
    when(accessEventRepository.save(any(AccessEvent.class)))
        .thenReturn(
            AccessEvent.builder()
                .id(4)
                .method(AccessMethod.PIN)
                .success(false)
                .cause("BLOCKED")
                .createdAt(Instant.parse("2026-06-03T12:03:00Z"))
                .build());

    pinService.recordAccessEvent(AccessMethod.PIN, false, "BLOCKED");

    verify(alarmEventService).createAlarm(AlarmCause.BRUTE_FORCE, "PIN");
    verify(blockService).createBlock("BLOCKED", 15);
  }

  @Test
  void recordAccessEvent_doorForcedCreatesDoorForcedAlarm() {
    when(accessEventRepository.save(any(AccessEvent.class)))
        .thenReturn(
            AccessEvent.builder()
                .id(5)
                .method(AccessMethod.RFID)
                .success(false)
                .cause("DOOR_FORCED")
                .createdAt(Instant.parse("2026-06-03T12:04:00Z"))
                .build());

    pinService.recordAccessEvent(AccessMethod.RFID, false, "DOOR_FORCED");

    verify(alarmEventService).createAlarm(AlarmCause.DOOR_FORCED, "RFID");
  }

  @Test
  void recordAccessEvent_successDoesNotCreateAlarm() {
    when(accessEventRepository.save(any(AccessEvent.class)))
        .thenReturn(
            AccessEvent.builder()
                .id(6)
                .method(AccessMethod.RFID)
                .success(true)
                .createdAt(Instant.parse("2026-06-03T12:05:00Z"))
                .build());

    pinService.recordAccessEvent(AccessMethod.RFID, true, null);

    verify(alarmEventService, times(0)).createAlarm(any(), any());
  }

  // ─── changePin ────────────────────────────────────────────────────────────

  @Test
  void changePin_deactivatesOldAndCreatesNew() {
    PinCredential oldCred = PinCredential.builder().id(1).pin("1234").active(true).build();

    PinCredential savedNew =
        PinCredential.builder()
            .id(2)
            .pin("5678")
            .active(true)
            .createdAt(Instant.parse("2026-06-03T12:00:00Z"))
            .updatedAt(Instant.parse("2026-06-03T12:00:00Z"))
            .build();

    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.of(oldCred));
    when(pinCredentialRepository.save(any(PinCredential.class))).thenReturn(savedNew);

    PinChangeResponse response = pinService.changePin("1234", "5678", "5678");

    assertFalse(oldCred.isActive(), "old credential must be deactivated");

    ArgumentCaptor<PinCredential> captor = ArgumentCaptor.forClass(PinCredential.class);
    verify(pinCredentialRepository, times(2)).save(captor.capture());

    List<PinCredential> allSaves = captor.getAllValues();
    assertEquals(oldCred, allSaves.get(0), "first save must be deactivated old credential");
    assertFalse(allSaves.get(0).isActive());

    PinCredential newCredRequest = allSaves.get(1);
    assertEquals("5678", newCredRequest.getPin());
    assertTrue(newCredRequest.isActive());
    assertNull(newCredRequest.getId(), "id must be null before save — auto-generated");
    assertNull(newCredRequest.getCreatedAt(), "createdAt must be null — server-side timestamp");

    assertEquals(Instant.parse("2026-06-03T12:00:00Z"), response.updatedAt());
  }

  @Test
  void changePin_throwsBadRequestWhenNewPinNot4Digits() {
    assertThrows(BadRequestException.class, () -> pinService.changePin("1234", "56", "56"));
    assertThrows(BadRequestException.class, () -> pinService.changePin("1234", "12345", "12345"));
    assertThrows(BadRequestException.class, () -> pinService.changePin("1234", "abcd", "abcd"));
  }

  @Test
  void changePin_throwsBadRequestWhenConfirmMismatch() {
    assertThrows(BadRequestException.class, () -> pinService.changePin("1234", "5678", "9999"));
  }

  @Test
  void changePin_throwsNoSuchElementWhenNoActivePin() {
    when(pinCredentialRepository.findByActive(true)).thenReturn(Optional.empty());

    assertThrows(NoSuchElementException.class, () -> pinService.changePin("1234", "5678", "5678"));
  }

  @Test
  void changePin_throwsUnprocessableEntityWhenOldPinWrong() {
    when(pinCredentialRepository.findByActive(true))
        .thenReturn(Optional.of(PinCredential.builder().pin("1234").active(true).build()));

    UnprocessableEntityException ex =
        assertThrows(
            UnprocessableEntityException.class, () -> pinService.changePin("0000", "5678", "5678"));

    assertEquals("The provided old PIN does not match the current PIN", ex.getMessage());
  }
}
