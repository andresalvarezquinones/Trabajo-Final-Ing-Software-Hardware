package com.iot.web;

import java.util.HashMap;
import java.util.Map;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iot.exceptions.BadRequestException;
import com.iot.models.enums.AlarmCause;
import com.iot.services.AlarmEventItemResponse;
import com.iot.services.AlarmEventService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for alarm-event queries consumed by the security dashboard.
 *
 * @see AlarmEventService
 */
@RestController
@RequestMapping("/api/alarms")
@RequiredArgsConstructor
public class AlarmController {

  private final AlarmEventService alarmEventService;

  @GetMapping
  public ResponseEntity<Map<String, Object>> getAlarms(
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size,
      @RequestParam(required = false) String cause) {

    AlarmCause alarmCause = null;
    if (cause != null) {
      try {
        alarmCause = AlarmCause.valueOf(cause);
      } catch (IllegalArgumentException e) {
        throw new BadRequestException(
            "Invalid cause: " + cause + ". Allowed values: BRUTE_FORCE, DOOR_FORCED, IR_INTRUSION");
      }
    }

    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "triggeredAt"));

    Page<AlarmEventItemResponse> resultPage = alarmEventService.getAlarms(alarmCause, pageable);

    Map<String, Object> pagination =
        Map.of(
            "page", resultPage.getNumber(),
            "size", resultPage.getSize(),
            "totalElements", resultPage.getTotalElements(),
            "totalPages", resultPage.getTotalPages());

    Map<String, Object> body = new HashMap<>();
    body.put("data", resultPage.getContent());
    body.put("error", null);
    body.put("pagination", pagination);
    return ResponseEntity.ok(body);
  }

  @PostMapping("/{id}/dismiss")
  public ResponseEntity<Map<String, Object>> dismissAlarm(
      @PathVariable Integer id, @RequestBody(required = false) DismissAlarmRequest request) {
    String dismissedBy = request != null ? request.dismissedBy() : null;
    AlarmEventItemResponse response = alarmEventService.dismissAlarm(id, dismissedBy);
    Map<String, Object> body = new HashMap<>();
    body.put("data", response);
    body.put("error", null);
    return ResponseEntity.ok(body);
  }

  /**
   * Dismisses the most recent active alarm. Called by the firmware when PIN or RFID card clears the
   * alarm locally. No request body needed — the firmware doesn't know the alarm ID.
   */
  @PostMapping("/dismiss-active")
  public ResponseEntity<Map<String, Object>> dismissActiveAlarm() {
    alarmEventService.dismissActiveAlarm();
    Map<String, Object> body = new HashMap<>();
    body.put("data", Map.of("message", "Active alarm dismissed"));
    body.put("error", null);
    return ResponseEntity.ok(body);
  }

  /**
   * Returns whether there is currently an active alarm. Polled by the firmware to synchronise its
   * local AlarmManager when the alarm is dismissed from the frontend.
   */
  @GetMapping("/active")
  public ResponseEntity<Map<String, Object>> isAlarmActive() {
    boolean active = alarmEventService.isAnyAlarmActive();
    Map<String, Object> body = new HashMap<>();
    body.put("data", Map.of("active", active));
    body.put("error", null);
    return ResponseEntity.ok(body);
  }
}
