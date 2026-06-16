package com.iot.web;

import java.util.HashMap;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.services.RfidValidationResponse;
import com.iot.services.RfidValidationService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for RFID card validation.
 *
 * <p>The firmware scans a card and sends its UID via {@code POST /api/rfid/validate}. The backend
 * checks whether the card is registered and active, returning authorisation status and the card
 * owner alias.
 */
@RestController
@RequestMapping("/api/rfid")
@RequiredArgsConstructor
public class RfidValidationController {

  private final RfidValidationService rfidValidationService;

  @PostMapping("/validate")
  public ResponseEntity<Map<String, Object>> validate(
      @Valid @RequestBody RfidValidationRequest request) {

    RfidValidationResponse response = rfidValidationService.validate(request.uid());

    Map<String, Object> body = new HashMap<>();
    body.put("data", response);
    body.put("error", null);
    return ResponseEntity.ok(body);
  }
}
