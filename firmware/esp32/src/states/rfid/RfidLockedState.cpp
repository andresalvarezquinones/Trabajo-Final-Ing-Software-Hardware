#include <Arduino.h>

#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/rfid/RfidLockedState.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Door locked. Red LED, buzzer OFF.
// Checks for forced door — same logic as PIN LockedState.

void RfidLockedState::enter(RfidControllerContext& ctx)
{
    ctx.leds.idle();              // red solid
    ctx.buzzer.turnOff();         // silence
    ctx.doorSensor.clearOpened(); // clear stale flag from previous state

    // If the door is already open when entering LOCKED, trigger alarm.
    if (ctx.doorSensor.isOpen())
    {
        ctx.alarm.trigger("RFID");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "RFID");
        ctx.doorSensor.clearOpened();
        Serial.println("[RFID] ⚠ Door was open on entry! ALARM.");
    }

    Serial.println("[RFID] LOCKED.");
}

// ── handle() ────────────────────────────────────────────────────────────────
// Check for card tap OR forced door.

void RfidLockedState::handle(RfidControllerContext& ctx)
{
    // ── Forced door detection ──
    if (ctx.doorSensor.wasOpened())
    {
        ctx.alarm.trigger("RFID");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "RFID");
        ctx.doorSensor.clearOpened();
        Serial.println("[RFID] ⚠ Forced door detected! ALARM.");
    }

    // Card tap
    if (!ctx.rfidReader.isCardPresent())
        return;

    std::string uid = ctx.rfidReader.readUid();
    if (uid.empty())
        return;

    ctx.lastUid = uid;
    Serial.print("[RFID] Card detected: ");
    Serial.println(uid.c_str());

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
    }
}

// ── exit() ───────────────────────────────────────────────────────────────────
// Nothing to clean up.

void RfidLockedState::exit(RfidControllerContext& ctx)
{
    (void)ctx;
}
