package com.iot.web;

import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.models.entities.SecurityConfig;
import com.iot.services.SecurityConfigService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for security configuration CRUD.
 *
 * <p>The firmware reads these params at boot ({@code GET}) and the admin modifies them via the
 * frontend ({@code PUT}).
 */
@RestController
@RequestMapping("/api/security")
@RequiredArgsConstructor
public class SecurityConfigController {

  private final SecurityConfigService securityConfigService;

  @GetMapping("/config")
  public ResponseEntity<Map<String, SecurityConfig>> getConfig() {
    return ResponseEntity.ok(Map.of("data", securityConfigService.getConfig()));
  }

  @PutMapping("/config")
  public ResponseEntity<Map<String, SecurityConfig>> updateConfig(
      @Valid @RequestBody SecurityConfigRequest request) {
    SecurityConfig updated =
        securityConfigService.updateConfig(
            request.maxAttempts(),
            request.windowSeconds(),
            request.blockMinutes(),
            request.postPinWindowSeconds());
    return ResponseEntity.ok(Map.of("data", updated));
  }
}
