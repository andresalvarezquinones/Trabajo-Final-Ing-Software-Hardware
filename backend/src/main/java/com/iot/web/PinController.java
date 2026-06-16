package com.iot.web;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.UnprocessableEntityException;
import com.iot.services.PinChangeResponse;
import com.iot.services.PinCurrentResponse;
import com.iot.services.PinService;

import lombok.RequiredArgsConstructor;

/**
 * Controller for PIN management: retrieval and change. Consumed by firmware (polling) and frontend
 * (dashboard).
 */
@RestController
@RequestMapping("/api/pin")
@RequiredArgsConstructor
public class PinController {

  private final PinService pinService;

  // 200 → { "data": { "pin": "...", "updatedAt": "..." } }
  // 404 → no active PIN configured
  @GetMapping("/current")
  public ResponseEntity<Map<String, PinCurrentResponse>> getCurrentPin() {
    return pinService
        .getActivePin()
        .map(response -> ResponseEntity.ok(Map.of("data", response)))
        .orElseThrow(() -> new NoSuchElementException("No active PIN configured"));
  }

  @PutMapping("/change")
  public ResponseEntity<Map<String, PinChangeResponse>> changePin(
      @Valid @RequestBody PinChangeRequest request) {
    PinChangeResponse response =
        pinService.changePin(request.oldPin(), request.newPin(), request.confirmPin());
    return ResponseEntity.ok(Map.of("data", response));
  }

  // ─── Local exception handlers (avoids touching GlobalExceptionHandler on this branch) ─────

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound(NoSuchElementException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(errorBody("PIN_NOT_FOUND", ex.getMessage()));
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(errorBody("VALIDATION_ERROR", ex.getMessage()));
  }

  @ExceptionHandler(UnprocessableEntityException.class)
  public ResponseEntity<Map<String, Object>> handleUnprocessable(UnprocessableEntityException ex) {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
        .body(errorBody("VALIDATION_ERROR", ex.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .findFirst()
            .map(err -> err.getDefaultMessage())
            .orElse("Validation failed");
    return ResponseEntity.badRequest().body(errorBody("VALIDATION_ERROR", message));
  }

  private static Map<String, Object> errorBody(String code, String message) {
    return Map.of("error", Map.of("code", code, "message", message, "details", List.of()));
  }
}
