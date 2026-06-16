package com.iot.exceptions;

/**
 * Thrown when attempting to dismiss an alarm that is already inactive. Maps to HTTP 409 Conflict
 * with code {@code ALARM_ALREADY_INACTIVE}.
 */
public class AlarmAlreadyInactiveException extends RuntimeException {

  public AlarmAlreadyInactiveException(String message) {
    super(message);
  }
}
