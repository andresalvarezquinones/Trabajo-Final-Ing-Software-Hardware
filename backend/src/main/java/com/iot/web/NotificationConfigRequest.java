package com.iot.web;

import jakarta.validation.constraints.NotBlank;

/**
 * Request body for {@code PUT /api/admin/notification-strategy}.
 *
 * @param strategy the notification channel to activate: {@code CONSOLE}, {@code EMAIL}, or {@code
 *     SMS}
 */
public record NotificationConfigRequest(
    @NotBlank(message = "strategy is required") String strategy) {}
