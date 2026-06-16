#include <Arduino.h>

#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/UnlockedState.hpp"

void UnlockedState::enter(PinControllerContext& ctx)
{
    // unlockedUntil was already set by the caller:
    //   - AlarmState sets it to 0 when door was open before PIN
    //     (no timeout → wait until door closes)
    //   - PinOkState sets it to now+postPinWindowMs via transitionTo
    //     (auto-close timer after opening the door)
    if (ctx.unlockedUntil != 0)
        Serial.println("[PIN] Door unlocked. Close it or wait for auto-lock.");
    else
        Serial.println("[PIN] Door unlocked (no timeout). Close the door to lock.");
}

void UnlockedState::handle(PinControllerContext& ctx)
{
    // Keypad is DISABLED in this state
    char key = ctx.keyboard.readKey();
    if (key != IKeyboard::NO_KEY)
        Serial.println("[PIN] Keypad locked. Close the door.");

    // Door closed → back to LOCKED (this works with or without timer)
    if (ctx.sensor.isClosed())
    {
        ctx.leds.idle();
        Serial.println("[PIN] Door closed. System locked.");
        Serial.println("[PIN] LOCKED. Enter PIN.");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        return;
    }

    // Auto-close timer (skipped when unlockedUntil == 0, meaning
    // the door was already open when the PIN was entered).
    if (ctx.unlockedUntil > 0 && ctx.time.now() >= ctx.unlockedUntil)
    {
        ctx.leds.idle();
        Serial.println("[PIN] Auto-lock timeout. System locked.");
        Serial.println("[PIN] LOCKED. Enter PIN.");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        return;
    }
}

void UnlockedState::exit(PinControllerContext& ctx)
{
    (void)ctx;
}
