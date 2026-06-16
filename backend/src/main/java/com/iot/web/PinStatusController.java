package com.iot.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.models.enums.AccessMethod;
import com.iot.services.AlarmEventService;
import com.iot.services.BlockService;
import com.iot.services.BlockStatusResponse;
import com.iot.services.PinService;
import com.iot.services.UnblockResponse;

import lombok.RequiredArgsConstructor;

/**
 * Controller for PIN status polling and admin unblock.
 *
 * <p>The firmware polls {@code GET /api/pin/status} every 5s while blocked to detect manual unblock
 * or block expiry. The frontend calls {@code POST /api/pin/unblock} when the admin clicks
 * "desbloquear".
 *
 * @see BlockService
 */
@RestController
@RequestMapping("/api/pin")
@RequiredArgsConstructor
public class PinStatusController {

  private final BlockService blockService;
  private final PinService pinService;
  private final AlarmEventService alarmEventService;

  @GetMapping("/status")
  public ResponseEntity<Map<String, BlockStatusResponse>> getStatus() {
    return ResponseEntity.ok(Map.of("data", blockService.getBlockStatus()));
  }

  @PostMapping("/unblock")
  public ResponseEntity<Map<String, UnblockResponse>> unblock() {
    pinService.recordAccessEvent(AccessMethod.PIN, false, "UNBLOCKED");
    blockService.closeActiveBlock();
    alarmEventService.dismissActiveAlarm();
    return ResponseEntity.ok(Map.of("data", new UnblockResponse(java.time.Instant.now())));
  }
}
