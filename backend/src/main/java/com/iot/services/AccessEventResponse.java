package com.iot.services;

import java.time.Instant;

/**
 * DTO returned after persisting an access event. Mirrors the {@code POST /api/access-events}
 * response contract.
 */
public record AccessEventResponse(Integer eventId, Instant receivedAt) {}
