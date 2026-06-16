#include <Arduino.h>

#include "states/BlockedState.hpp"
#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"

void BlockedState::enter(PinControllerContext& ctx)
{
    ctx.leds.idle();
    ctx.sensor.clearOpened(); // to avoid noise from the jumpers

    // If the door is already open when entering BLOCKED, trigger alarm.
    // RF-03.2: sistema bloqueado + puerta abierta = alarma.
    if (ctx.sensor.isOpen())
    {
        ctx.alarm.trigger("PIN");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "PIN");
        Serial.println("[PIN] ⚠ Door was open while blocking! ALARM.");
    }

    Serial.println("[PIN] ⛔ BLOCKED. Too many failures.");
}

void BlockedState::handle(PinControllerContext& ctx)
{
    // Forced door → alarm
    if (ctx.sensor.wasOpened())
    {
        ctx.alarm.trigger("PIN");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "PIN");
        ctx.sensor.clearOpened();
        return;
    }

    // Timer expired → back to LOCKED
    if (ctx.time.now() >= ctx.blockedUntil)
    {
        ctx.bruteForce.reset();
        ctx.leds.idle();
        Serial.println("[PIN] Auto-unblocked after block period. Back to LOCKED.");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        return;
    }

    // Keypad is ignored — no readKey() call here
}

void BlockedState::exit(PinControllerContext& ctx)
{
    (void)ctx;
}
