package com.iot.web;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Request body for {@code PUT /api/pin/change}.
 *
 * <p>PINs are transmitted as strings (not integers) to support leading zeros.
 *
 * @param oldPin Current active PIN
 * @param newPin New 4-digit PIN
 * @param confirmPin Must match {@code newPin}
 */
public record PinChangeRequest(
    @NotNull(message = "oldPin is required") String oldPin,
    @NotNull(message = "newPin is required")
        @Pattern(regexp = "\\d{4}", message = "newPin must be exactly 4 digits")
        String newPin,
    @NotNull(message = "confirmPin is required") String confirmPin) {}
