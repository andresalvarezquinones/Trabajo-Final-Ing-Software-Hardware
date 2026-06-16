package com.iot.services;

import java.time.Instant;

/** Response DTO for {@code POST /api/pin/unblock}. */
public record UnblockResponse(Instant unblockedAt) {}
