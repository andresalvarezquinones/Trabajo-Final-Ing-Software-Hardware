#include <Arduino.h>

#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/PinOkState.hpp"

void PinOkState::enter(PinControllerContext& ctx)
{
    ctx.leds.success();
    unsigned long seconds = ctx.postPinWindowMs / 1000;
    Serial.print("[PIN] PIN_OK. ");
    Serial.print(seconds);
    Serial.println("s to open the door.");
}

void PinOkState::handle(PinControllerContext& ctx)
{
    // Keypad is disabled during the window
    char key = ctx.keyboard.readKey();
    if (key != IKeyboard::NO_KEY)
        Serial.println("[PIN] Keypad locked. Open the door.");

    // Door opened (or already open) → transition to UNLOCKED
    if (ctx.sensor.wasOpened() || ctx.sensor.isOpen())
    {
        if (ctx.sensor.wasOpened())
            ctx.sensor.clearOpened();
        Serial.println("[PIN] Door opened. UNLOCKED.");
        ctx.controller.transitionTo(ctx.controller.unlockedState(), ctx);
        return;
    }

    // Window expired → post TIMEOUT and go back to LOCKED
    if (ctx.time.now() >= ctx.pinOkUntil)
    {
        Serial.println("[PIN] Window expired. Back to LOCKED.");
        ctx.api.postAccessEvent(false, "TIMEOUT", "PIN");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        return;
    }
}

void PinOkState::exit(PinControllerContext& ctx)
{
    (void)ctx;
}
