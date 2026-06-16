package com.iot.web;

import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.services.BlockService;
import com.iot.services.BlockStatusResponse;

import lombok.RequiredArgsConstructor;

/**
 * Controller for system lock status polling by the ESP32 firmware at boot.
 *
 * <p>The firmware calls {@code GET /api/system/lock-status} once at boot to synchronise its local
 * state with the backend. If the backend reports {@code blocked: true} (a block survived a firmware
 * restart), the ESP32 transitions to {@code BlockedState} instead of {@code LockedState}.
 *
 * <p>This endpoint uses the same {@link BlockService#getBlockStatus()} method as {@code GET
 * /api/pin/status}, which auto-expires blocks whose duration has elapsed.
 *
 * @see BlockService
 * @see com.iot.web.PinStatusController
 */
@RestController
@RequestMapping("/api/system")
@RequiredArgsConstructor
public class SystemLockController {

  private final BlockService blockService;

  @GetMapping("/lock-status")
  public ResponseEntity<Map<String, BlockStatusResponse>> getLockStatus() {
    return ResponseEntity.ok(Map.of("data", blockService.getBlockStatus()));
  }
}
