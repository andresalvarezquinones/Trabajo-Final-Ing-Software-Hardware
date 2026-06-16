#include <Arduino.h>

#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/rfid/RfidIdleState.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Waiting state. LED red, ready for a card. Door should be closed.

void RfidIdleState::enter(RfidControllerContext& ctx)
{
    ctx.leds.idle();              // red solid
    ctx.lastUid = "";             // clear last UID
    ctx.doorSensor.clearOpened(); // clear stale flag from previous state
    Serial.println("[RFID] IDLE. Waiting for card...");
}

// ── handle() ────────────────────────────────────────────────────────────────
// Check for card tap OR forced door.

void RfidIdleState::handle(RfidControllerContext& ctx)
{
    // ── Forced door detection ──
    if (ctx.doorSensor.wasOpened())
    {
        ctx.alarm.trigger("RFID");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "RFID");
        ctx.doorSensor.clearOpened();
        Serial.println("[RFID] ⚠ Forced door detected! ALARM.");
    }

    if (!ctx.rfidReader.isCardPresent())
        return;

    std::string uid = ctx.rfidReader.readUid();
    if (uid.empty())
        return; // read failed or debounce

    ctx.lastUid = uid;
    Serial.print("[RFID] Card detected: ");
    Serial.println(uid.c_str());

    // Validate via backend
    bool authorised = ctx.api.validateRfid(uid, "counter-1");

    if (authorised)
    {
        // If alarm is active, only RFID-sourced alarms can be cleared here.
        // PIN/IR-sourced alarms must be dismissed from their own controller.
        if (ctx.alarm.isActive())
        {
            const char* src = ctx.alarm.source();
            if (src != nullptr && strcmp(src, "RFID") == 0)
            {
                ctx.alarm.clear();
                ctx.api.dismissActiveAlarm();
                Serial.println("[RFID] ✅ Alarm cleared via card. Access NOT granted.");
                return;
            }
            // Alarm from PIN or IR — RFID card cannot help, deny access.
            Serial.println("[RFID] ❌ Alarm requires PIN to deactivate. Access denied.");
            return;
        }
        Serial.println("[RFID] ✅ Authorised");
        ctx.controller.transitionTo(ctx.controller.timeWindowState(), ctx);
    }
    else
    {
        Serial.println("[RFID] ❌ Denied");
        ctx.api.postAccessEvent(false, "INVALID_CARD", "RFID");
        // Stay in IDLE — red LED already on
    }
}

// ── exit() ───────────────────────────────────────────────────────────────────
// Nothing to clean up.

void RfidIdleState::exit(RfidControllerContext& ctx)
{
    (void)ctx;
}
