package com.iot.web;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.models.entities.NotificationConfig;
import com.iot.services.NotificationConfigService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for reading and updating the active notification strategy.
 *
 * <p>The admin changes the channel (CONSOLE / EMAIL / SMS) from the frontend — no backend restart
 * required. The selected strategy applies immediately to all subsequent alarm notifications.
 *
 * @see NotificationConfigService
 * @see com.iot.services.NotificationStrategy
 */
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminNotificationController {

  private final NotificationConfigService notificationConfigService;

  @GetMapping("/notification-strategy")
  public ResponseEntity<Map<String, NotificationConfig>> getStrategy() {
    return ResponseEntity.ok(Map.of("data", notificationConfigService.getConfig()));
  }

  @PutMapping("/notification-strategy")
  public ResponseEntity<Map<String, NotificationConfig>> updateStrategy(
      @Valid @RequestBody NotificationConfigRequest request) {
    NotificationConfig updated = notificationConfigService.updateConfig(request.strategy());
    return ResponseEntity.ok(Map.of("data", updated));
  }
}
