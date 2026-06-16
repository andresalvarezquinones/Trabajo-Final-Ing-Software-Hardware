package com.iot.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;

public record IrEventRequest(
    @NotBlank(message = "sensorId is required") String sensorId,
    @PositiveOrZero(message = "pulseCount must be >= 0") int pulseCount) {}
