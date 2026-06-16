package com.iot.services;

import java.time.Instant;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.iot.exceptions.AlarmAlreadyInactiveException;
import com.iot.exceptions.NotFoundException;
import com.iot.models.entities.AlarmEvent;
import com.iot.models.enums.AlarmCause;
import com.iot.repositories.AlarmEventRepository;

import lombok.RequiredArgsConstructor;

/** Service layer for alarm-event queries consumed by the security dashboard. */
@Service
@RequiredArgsConstructor
public class AlarmEventService {

  private final AlarmEventRepository alarmEventRepository;
  private final NotificationService notificationService;

  @Transactional
  public AlarmEvent createAlarm(AlarmCause cause, String method) {
    AlarmEvent alarm = AlarmEvent.builder().cause(cause).method(method).active(true).build();
    AlarmEvent saved = alarmEventRepository.save(alarm);

    notificationService.notifyAlarm(
        new AlarmDetails(saved.getId(), method, cause.name(), saved.getTriggeredAt()));

    return saved;
  }

  /**
   * Returns a paginated page of alarm events, optionally filtered by cause.
   *
   * @param cause the alarm cause to filter by, or {@code null} to return all events
   * @param pageable pagination and sort parameters
   * @return page of response items ordered by {@code triggeredAt} descending
   */
  public Page<AlarmEventItemResponse> getAlarms(AlarmCause cause, Pageable pageable) {
    Page<AlarmEvent> page;
    if (cause == null) {
      page = alarmEventRepository.findAll(pageable);
    } else {
      page = alarmEventRepository.findByCause(cause, pageable);
    }
    return page.map(AlarmEventItemResponse::fromEntity);
  }

  /**
   * Dismisses an active alarm, recording who dismissed it and when.
   *
   * @param id the alarm event ID to dismiss
   * @param dismissedBy who dismissed the alarm (may be {@code null}, defaults to {@code "unknown"})
   * @return the updated alarm event with {@code active=false} and dismiss fields set
   * @throws com.iot.exceptions.NotFoundException if no alarm exists with the given id
   * @throws AlarmAlreadyInactiveException if the alarm is already inactive
   */
  public AlarmEventItemResponse dismissAlarm(Integer id, String dismissedBy) {
    AlarmEvent event =
        alarmEventRepository
            .findById(id)
            .orElseThrow(() -> new NotFoundException("Alarm not found with id: " + id));

    if (!event.isActive()) {
      throw new AlarmAlreadyInactiveException("Alarm is already inactive with id: " + id);
    }

    event.setActive(false);
    event.setDismissedAt(Instant.now());
    event.setDismissedBy(dismissedBy != null ? dismissedBy : "unknown");
    alarmEventRepository.save(event);

    return AlarmEventItemResponse.fromEntity(event);
  }

  /**
   * Dismisses the most recently triggered active alarm, if any. Called by the firmware when PIN or
   * RFID clears the alarm.
   */
  @Transactional
  public void dismissActiveAlarm() {
    alarmEventRepository
        .findTopByActiveTrueOrderByTriggeredAtDesc()
        .ifPresent(
            alarm -> {
              alarm.setActive(false);
              alarm.setDismissedAt(Instant.now());
              alarm.setDismissedBy("firmware");
              alarmEventRepository.save(alarm);
            });
  }

  /**
   * Returns whether there is currently an active alarm in the database. Used by the firmware to
   * synchronise its local AlarmManager when the alarm is dismissed from the frontend.
   */
  public boolean isAnyAlarmActive() {
    return alarmEventRepository.findTopByActiveTrueOrderByTriggeredAtDesc().isPresent();
  }
}
