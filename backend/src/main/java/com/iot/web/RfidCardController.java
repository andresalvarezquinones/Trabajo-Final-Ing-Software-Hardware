package com.iot.web;

import java.util.HashMap;
import java.util.Map;

import jakarta.validation.Valid;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.iot.services.RfidCardResponse;
import com.iot.services.RfidCardService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for RFID card management (CRUD).
 *
 * <p>Provides endpoints to list, register, and deactivate RFID cards. Consumed by the frontend
 * dashboard's card management screen (HU-005 ST-003).
 */
@RestController
@RequestMapping("/api/rfid/cards")
@RequiredArgsConstructor
public class RfidCardController {

  private final RfidCardService rfidCardService;

  @GetMapping
  public ResponseEntity<Map<String, Object>> getCards(
      @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {

    PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
    Page<RfidCardResponse> resultPage = rfidCardService.getCards(pageable);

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

  @PostMapping
  public ResponseEntity<Map<String, Object>> createCard(
      @Valid @RequestBody RfidCardRequest request) {

    RfidCardResponse response = rfidCardService.createCard(request.uid(), request.description());

    Map<String, Object> body = new HashMap<>();
    body.put("data", response);
    body.put("error", null);
    return ResponseEntity.status(HttpStatus.CREATED).body(body);
  }

  @DeleteMapping("/{uid}")
  public ResponseEntity<Map<String, Object>> deactivateCard(@PathVariable String uid) {
    rfidCardService.deactivateCard(uid);

    Map<String, Object> body = new HashMap<>();
    body.put("data", Map.of("message", "Tarjeta " + uid + " desactivada correctamente"));
    body.put("error", null);
    return ResponseEntity.ok(body);
  }
}
