package com.iot.web;

import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.iot.exceptions.AlarmAlreadyInactiveException;
import com.iot.exceptions.BadRequestException;
import com.iot.exceptions.DuplicateUidException;
import com.iot.exceptions.NotFoundException;
import com.iot.exceptions.UnprocessableEntityException;

/** Maps exceptions to the standard nested error JSON structure. */
@RestControllerAdvice
public class GlobalExceptionHandler {

  private static Map<String, Object> errorBody(String code, String message) {
    return Map.of("error", Map.of("code", code, "message", message, "details", List.of()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException ex) {
    String message =
        ex.getBindingResult().getFieldErrors().stream()
            .map(FieldError::getDefaultMessage)
            .filter(Objects::nonNull)
            .findFirst()
            .orElse("validation failed");
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(errorBody("VALIDATION_ERROR", message));
  }

  @ExceptionHandler(BadRequestException.class)
  public ResponseEntity<Map<String, Object>> handleBadRequest(BadRequestException ex) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
        .body(errorBody("VALIDATION_ERROR", ex.getMessage()));
  }

  @ExceptionHandler(UnprocessableEntityException.class)
  public ResponseEntity<Map<String, Object>> handleUnprocessableEntity(
      UnprocessableEntityException ex) {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
        .body(errorBody("VALIDATION_ERROR", ex.getMessage()));
  }

  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<Map<String, Object>> handleNoSuchElement(NoSuchElementException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(errorBody("PIN_NOT_FOUND", ex.getMessage()));
  }

  @ExceptionHandler(DuplicateUidException.class)
  public ResponseEntity<Map<String, Object>> handleDuplicateUid(DuplicateUidException ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(errorBody("DUPLICATE_UID", ex.getMessage()));
  }

  @ExceptionHandler(NotFoundException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound(NotFoundException ex) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .body(errorBody("NOT_FOUND", ex.getMessage()));
  }

  @ExceptionHandler(AlarmAlreadyInactiveException.class)
  public ResponseEntity<Map<String, Object>> handleAlreadyInactive(
      AlarmAlreadyInactiveException ex) {
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(errorBody("ALARM_ALREADY_INACTIVE", ex.getMessage()));
  }
}
