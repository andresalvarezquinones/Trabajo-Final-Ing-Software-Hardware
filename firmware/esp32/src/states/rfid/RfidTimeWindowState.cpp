#include <Arduino.h>

#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/rfid/RfidTimeWindowState.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Card valid. Green LED, 10-second window to open the door.

void RfidTimeWindowState::enter(RfidControllerContext& ctx)
{
    ctx.leds.success(); // green solid
    ctx.windowStartMs = ctx.time.now();
    ctx.api.postAccessEvent(true, nullptr, "RFID");
    Serial.println("[RFID] TIME_WINDOW. 10s to open the door.");
}

// ── handle() ────────────────────────────────────────────────────────────────
// Check: door opened (→ OPEN_PHASE_1) or timeout (→ LOCKED).

void RfidTimeWindowState::handle(RfidControllerContext& ctx)
{
    // 1. Door opened within window → OPEN_PHASE_1
    if (ctx.doorSensor.isOpen())
    {
        Serial.println("[RFID] Door opened within window.");
        ctx.controller.transitionTo(ctx.controller.openPhase1State(), ctx);
        return;
    }

    // 2. 10s expired without opening → LOCKED
    unsigned long elapsed = ctx.time.now() - ctx.windowStartMs;
    if (elapsed >= RfidTiming::TIME_WINDOW_MS)
    {
        Serial.println("[RFID] ⏰ Window expired (10s).");
        ctx.api.postAccessEvent(false, "TIMEOUT", "RFID");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
    }
}

// ── exit() ───────────────────────────────────────────────────────────────────
// Nothing to clean up.

void RfidTimeWindowState::exit(RfidControllerContext& ctx)
{
    (void)ctx;
}
