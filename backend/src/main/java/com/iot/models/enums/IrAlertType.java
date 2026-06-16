package com.iot.models.enums;

/**
 * IR sensor alert classification.
 *
 * <ul>
 *   <li>{@code ALERT} — informativa, typically when a door is open
 *   <li>{@code ALARM} — intrusion, when all doors are closed
 * </ul>
 */
public enum IrAlertType {
  ALERT,
  ALARM
}
