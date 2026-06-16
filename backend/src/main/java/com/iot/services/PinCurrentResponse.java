package com.iot.services;

import java.time.Instant;

/** DTO for GET /api/pin/current response: pin + timestamp. */
public record PinCurrentResponse(String pin, Instant updatedAt) {}
