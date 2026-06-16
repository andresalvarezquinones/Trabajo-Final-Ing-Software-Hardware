package com.iot.models.enums;

/**
 * Defines the possible methods used to authenticate an access attempt.
 *
 * <ul>
 *   <li>{@link #PIN} — keypad-entered PIN code verified against stored PIN
 *   <li>{@link #RFID} — RFID card/tag scanned by the reader
 * </ul>
 */
public enum AccessMethod {
  PIN,
  RFID
}
