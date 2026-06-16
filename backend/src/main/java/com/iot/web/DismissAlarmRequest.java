package com.iot.web;

/**
 * Request body for {@code POST /api/alarms/{id}/dismiss}.
 *
 * @param dismissedBy who dismissed the alarm (optional, defaults to {@code "unknown"})
 */
public record DismissAlarmRequest(String dismissedBy) {}
