package com.iot.services;

import java.time.Instant;

public record IrEventResponse(Integer eventId, Instant receivedAt) {}
