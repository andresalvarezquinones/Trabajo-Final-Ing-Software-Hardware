package com.iot.exceptions;

public class DuplicateUidException extends RuntimeException {
  public DuplicateUidException(String message) {
    super(message);
  }
}
