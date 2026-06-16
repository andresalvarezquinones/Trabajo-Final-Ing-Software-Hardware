package com.iot.services;

import java.time.Instant;

/** DTO for PUT /api/pin/change response: timestamp of the new credential. */
public record PinChangeResponse(Instant updatedAt) {}
