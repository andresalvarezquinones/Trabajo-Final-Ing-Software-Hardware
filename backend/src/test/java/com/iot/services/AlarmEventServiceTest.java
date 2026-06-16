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
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.domain.Sort.Direction;

import com.iot.exceptions.AlarmAlreadyInactiveException;
import com.iot.exceptions.NotFoundException;
import com.iot.models.entities.AlarmEvent;
import com.iot.models.enums.AlarmCause;
import com.iot.repositories.AlarmEventRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AlarmEventServiceTest {

  @Mock private AlarmEventRepository alarmEventRepository;
  @Mock private NotificationService notificationService;

  @InjectMocks private AlarmEventService alarmEventService;

  // ─── fixtures ─────────────────────────────────────────────────────────────

  private final AlarmEvent bruteForceEvent =
      AlarmEvent.builder()
          .id(1)
          .cause(AlarmCause.BRUTE_FORCE)
          .method("PIN")
          .active(true)
          .triggeredAt(Instant.parse("2026-06-15T10:00:00Z"))
          .dismissedAt(null)
          .dismissedBy(null)
          .build();

  private final AlarmEvent irIntrusionEvent =
      AlarmEvent.builder()
          .id(2)
          .cause(AlarmCause.IR_INTRUSION)
          .method("IR")
          .active(true)
          .triggeredAt(Instant.parse("2026-06-15T11:00:00Z"))
          .dismissedAt(null)
          .dismissedBy(null)
          .build();

  private final AlarmEvent dismissedEvent =
      AlarmEvent.builder()
          .id(3)
          .cause(AlarmCause.DOOR_FORCED)
          .method("RFID")
          .active(false)
          .triggeredAt(Instant.parse("2026-06-15T09:00:00Z"))
          .dismissedAt(Instant.parse("2026-06-15T09:30:00Z"))
          .dismissedBy("admin")
          .build();

  // ─── createAlarm ─────────────────────────────────────────────────────────

  @Test
  void createsAndReturnsActiveAlarmAndNotifies() {
    AlarmCause cause = AlarmCause.IR_INTRUSION;
    AlarmEvent expected = AlarmEvent.builder().id(4).cause(cause).method("IR").active(true).build();

    when(alarmEventRepository.save(any())).thenReturn(expected);

    AlarmEvent result = alarmEventService.createAlarm(cause, "IR");

    assertThat(result.getId()).isEqualTo(4);
    assertThat(result.getCause()).isEqualTo(cause);
    assertThat(result.isActive()).isTrue();
    verify(alarmEventRepository).save(any());
    verify(notificationService).notifyAlarm(any(AlarmDetails.class));
  }

  // ─── getAlarms — no filter (null) ───────────────────────────────────────

  @Test
  void returnsAllAlarmsWhenCauseIsNull() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Direction.DESC, "triggeredAt"));
    when(alarmEventRepository.findAll(any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(bruteForceEvent, irIntrusionEvent)));

    Page<AlarmEventItemResponse> result = alarmEventService.getAlarms(null, pageable);

    assertThat(result.getContent()).hasSize(2);
    assertThat(result.getContent().get(0).cause()).isEqualTo(AlarmCause.BRUTE_FORCE);
    assertThat(result.getContent().get(1).cause()).isEqualTo(AlarmCause.IR_INTRUSION);
    verify(alarmEventRepository).findAll(any(Pageable.class));
  }

  // ─── getAlarms — filter by cause ─────────────────────────────────────────

  @Test
  void filtersByCauseWhenProvided() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Direction.DESC, "triggeredAt"));
    when(alarmEventRepository.findByCause(AlarmCause.BRUTE_FORCE, pageable))
        .thenReturn(new PageImpl<>(List.of(bruteForceEvent)));

    Page<AlarmEventItemResponse> result =
        alarmEventService.getAlarms(AlarmCause.BRUTE_FORCE, pageable);

    assertThat(result.getContent()).hasSize(1);
    assertThat(result.getContent().get(0).cause()).isEqualTo(AlarmCause.BRUTE_FORCE);
    verify(alarmEventRepository).findByCause(AlarmCause.BRUTE_FORCE, pageable);
  }

  // ─── getAlarms — pagination metadata ─────────────────────────────────────

  @Test
  void preservesPaginationMetadata() {
    Pageable pageable = PageRequest.of(1, 5, Sort.by(Direction.DESC, "triggeredAt"));
    when(alarmEventRepository.findAll(any(Pageable.class)))
        .thenReturn(new PageImpl<>(List.of(bruteForceEvent), pageable, 20));

    Page<AlarmEventItemResponse> result = alarmEventService.getAlarms(null, pageable);

    assertThat(result.getNumber()).isEqualTo(1);
    assertThat(result.getSize()).isEqualTo(5);
    assertThat(result.getTotalElements()).isEqualTo(20);
    assertThat(result.getTotalPages()).isEqualTo(4);
  }

  // ─── getAlarms — empty result ────────────────────────────────────────────

  @Test
  void returnsEmptyPageWhenNoAlarms() {
    Pageable pageable = PageRequest.of(0, 10, Sort.by(Direction.DESC, "triggeredAt"));
    when(alarmEventRepository.findAll(any(Pageable.class))).thenReturn(Page.empty());

    Page<AlarmEventItemResponse> result = alarmEventService.getAlarms(null, pageable);

    assertThat(result.getContent()).isEmpty();
    assertThat(result.getTotalElements()).isZero();
  }

  // ─── fromEntity mapping ──────────────────────────────────────────────────

  @Test
  void mapsEntityToResponseCorrectly() {
    AlarmEventItemResponse response = AlarmEventItemResponse.fromEntity(bruteForceEvent);

    assertThat(response.id()).isEqualTo(1);
    assertThat(response.cause()).isEqualTo(AlarmCause.BRUTE_FORCE);
    assertThat(response.method()).isEqualTo("PIN");
    assertThat(response.active()).isTrue();
    assertThat(response.triggeredAt()).isEqualTo(Instant.parse("2026-06-15T10:00:00Z"));
    assertThat(response.dismissedAt()).isNull();
    assertThat(response.dismissedBy()).isNull();
  }

  // ─── dismissAlarm ────────────────────────────────────────────────────────

  @Test
  void dismissAlarmSetsActiveFalseAndDismissedAt() {
    when(alarmEventRepository.findById(1)).thenReturn(Optional.of(bruteForceEvent));
    when(alarmEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    AlarmEventItemResponse result = alarmEventService.dismissAlarm(1, null);

    assertThat(result.active()).isFalse();
    assertThat(result.dismissedAt()).isNotNull();
    assertThat(result.dismissedBy()).isEqualTo("unknown");
    verify(alarmEventRepository).save(bruteForceEvent);
  }

  @Test
  void dismissAlarmDefaultsToUnknownWhenDismissedByIsNull() {
    when(alarmEventRepository.findById(1)).thenReturn(Optional.of(bruteForceEvent));
    when(alarmEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    alarmEventService.dismissAlarm(1, null);

    assertThat(bruteForceEvent.getDismissedBy()).isEqualTo("unknown");
  }

  @Test
  void dismissAlarmPersistsDismissedBy() {
    when(alarmEventRepository.findById(1)).thenReturn(Optional.of(bruteForceEvent));
    when(alarmEventRepository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));

    AlarmEventItemResponse result = alarmEventService.dismissAlarm(1, "tech-support");

    assertThat(result.dismissedBy()).isEqualTo("tech-support");
    assertThat(bruteForceEvent.getDismissedBy()).isEqualTo("tech-support");
  }

  @Test
  void dismissAlarmThrowsNotFoundExceptionOnMissingId() {
    when(alarmEventRepository.findById(999)).thenReturn(Optional.empty());

    assertThatThrownBy(() -> alarmEventService.dismissAlarm(999, null))
        .isInstanceOf(NotFoundException.class)
        .hasMessageContaining("999");
  }

  @Test
  void dismissAlarmThrowsAlarmAlreadyInactiveExceptionOnInactive() {
    when(alarmEventRepository.findById(3)).thenReturn(Optional.of(dismissedEvent));

    assertThatThrownBy(() -> alarmEventService.dismissAlarm(3, null))
        .isInstanceOf(AlarmAlreadyInactiveException.class);

    verify(alarmEventRepository, never()).save(any());
  }
}
