package com.iot.models.enums;

/**
 * Defines the possible causes for an alarm event.
 *
 * <ul>
 *   <li>{@link #BRUTE_FORCE} — repeated PIN failures detected
 *   <li>{@link #DOOR_FORCED} — door opened without authorisation
 *   <li>{@link #IR_INTRUSION} — infrared sensor triggered
 * </ul>
 */
public enum AlarmCause {
  BRUTE_FORCE,
  DOOR_FORCED,
  IR_INTRUSION
}
