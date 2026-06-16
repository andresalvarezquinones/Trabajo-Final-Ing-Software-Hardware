package com.iot.services;

import java.time.Instant;

/**
 * Response DTO for {@code GET /api/pin/status}.
 *
 * @param blocked whether the PIN is currently blocked
 * @param remainingSeconds seconds remaining until the block auto-expires (0 when not blocked)
 * @param blockedAt server-side timestamp when the block started (null when not blocked)
 */
public record BlockStatusResponse(boolean blocked, long remainingSeconds, Instant blockedAt) {}
