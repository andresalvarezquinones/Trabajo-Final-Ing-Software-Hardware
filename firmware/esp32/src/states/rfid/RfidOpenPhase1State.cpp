#include <Arduino.h>

#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/rfid/RfidOpenPhase1State.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Door opened. 4-minute counter starts (buzzer at 3min). Green LED stays on.

void RfidOpenPhase1State::enter(RfidControllerContext& ctx)
{
    ctx.openStartMs = ctx.time.now();
    Serial.println("[RFID] OPEN_PHASE_1. Door open. 4min counter (buzzer at 3min).");
}

// ── handle() ────────────────────────────────────────────────────────────────
// Check: 2min passed (→ OPEN_PHASE_2 / buzzer) or card tapped again (→ LOCKED).

void RfidOpenPhase1State::handle(RfidControllerContext& ctx)
{
    unsigned long elapsed = ctx.time.now() - ctx.openStartMs;

    // 1. 2min passed → OPEN_PHASE_2 (buzzer starts)
    if (elapsed >= RfidTiming::BUZZER_START_MS)
    {
        Serial.println("[RFID] 2min passed → buzzer phase.");
        ctx.controller.transitionTo(ctx.controller.openPhase2State(), ctx);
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

void RfidOpenPhase1State::exit(RfidControllerContext& ctx)
{
    (void)ctx;
}
