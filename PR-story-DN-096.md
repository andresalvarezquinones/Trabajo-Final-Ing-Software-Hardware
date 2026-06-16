## Description

Merges **DN-096** — Strategy pattern for alarm notifications. Wires `NotificationService` into `AlarmEventService`, so every alarm trigger dispatches a notification through the configured strategy.

## What's included

**Strategy pattern (5 commits)**
- `NotificationStrategy` interface + `AlarmDetails` value object
- `ConsoleNotificationStrategy` (default: logs to SLF4J)
- `EmailNotificationStrategy` stub (placeholder for `JavaMailSender`)
- `SmsNotificationStrategy` stub (placeholder for SMS provider)
- `NotificationService` context delegating to the active strategy
- Wired into `AlarmEventService.createAlarm()` — fires on every alarm

**Configuration**
- `notification.strategy=CONSOLE` (default), `=EMAIL`, or `=SMS`

**Tests**: 5 test files, all passing.

## No conflicts

Rebased on latest `test-integration`.
