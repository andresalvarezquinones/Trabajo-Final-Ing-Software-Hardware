package com.iot.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Request body for {@code PUT /api/security/config}.
 *
 * @param maxAttempts failed attempts before brute-force block (1–99)
 * @param windowSeconds sliding window for counting failures (1–300)
 * @param blockMinutes block duration (1–1440)
 * @param postPinWindowSeconds window after correct PIN (5–300)
 */
public record SecurityConfigRequest(
    @Min(value = 1, message = "maxAttempts must be at least 1")
        @Max(value = 99, message = "maxAttempts must be at most 99")
        int maxAttempts,
    @Min(value = 1, message = "windowSeconds must be at least 1")
        @Max(value = 300, message = "windowSeconds must be at most 300")
        int windowSeconds,
    @Min(value = 1, message = "blockMinutes must be at least 1")
        @Max(value = 1440, message = "blockMinutes must be at most 1440")
        int blockMinutes,
    @Min(value = 5, message = "postPinWindowSeconds must be at least 5")
        @Max(value = 300, message = "postPinWindowSeconds must be at most 300")
        int postPinWindowSeconds) {}
