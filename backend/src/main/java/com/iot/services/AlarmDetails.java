package com.iot.services;

import java.time.Instant;

/**
 * Value object carrying alarm context for notification strategies.
 *
 * @param alarmEventId the AlarmEvent ID this notification is about
 * @param method access method that triggered the alarm (PIN, RFID, IR)
 * @param cause reason for the alarm (BLOCKED, DOOR_FORCED, IR_INTRUSION)
 * @param timestamp when the alarm was detected
 */
public record AlarmDetails(Integer alarmEventId, String method, String cause, Instant timestamp) {}
