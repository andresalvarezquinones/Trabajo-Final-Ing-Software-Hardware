#include <Arduino.h>

#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/rfid/RfidOpenPhase2State.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Last minute. Buzzer ON.

void RfidOpenPhase2State::enter(RfidControllerContext& ctx)
{
    ctx.buzzer.turnOn();
    Serial.println("[RFID] OPEN_PHASE_2. Buzzer ON (1min warning).");
}

// ── handle() ────────────────────────────────────────────────────────────────
// Check: 3min total passed (→ LOCKED) or card tapped again (→ LOCKED).

void RfidOpenPhase2State::handle(RfidControllerContext& ctx)
{
    unsigned long elapsed = ctx.time.now() - ctx.openStartMs;

    // 1. 4min total passed → auto-lock
    if (elapsed >= RfidTiming::OPEN_DURATION_MS)
    {
        Serial.println("[RFID] ⏰ 4min expired. Auto-lock.");
        ctx.api.postAccessEvent(false, "AUTO_LOCK", "RFID");
        ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        return;
    }

    // 2. Card tapped again → manual lock (AC-06)
    if (ctx.rfidReader.isCardPresent())
    {
        std::string uid = ctx.rfidReader.readUid();
        if (!uid.empty() && uid == ctx.lastUid)
        {
            Serial.println("[RFID] Card re-tapped → manual lock.");
            ctx.api.postAccessEvent(false, "MANUAL_LOCK", "RFID");
            ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        }
    }
}

// ── exit() ───────────────────────────────────────────────────────────────────
// Nothing to clean up.

void RfidOpenPhase2State::exit(RfidControllerContext& ctx)
{
    (void)ctx;
}
