#include <Arduino.h>

#include "states/AlarmState.hpp"
#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/StateTiming.hpp"

void AlarmState::enter(PinControllerContext& ctx)
{
    ctx.pinEntry.reset();
    ctx.leds.idle(); // show door as locked (red), alarm blink handled by SystemController

    const char* src = ctx.alarm.source();
    if (src != nullptr && strcmp(src, "RFID") == 0)
        Serial.println("[ALARM] ⚠ ALARM ACTIVE. Tap RFID card to deactivate.");
    else if (ctx.bruteForce.isBlocked())
        Serial.println("[ALARM] ⚠ ALARM ACTIVE. Unblock from frontend.");
    else
        Serial.println("[ALARM] ⚠ ALARM ACTIVE. Enter PIN to deactivate.");
}

void AlarmState::handle(PinControllerContext& ctx)
{
    // ── Input timeout: clear buffer after 10s of inactivity ──
    if (ctx.pinEntry.enteredCount() > 0 && ctx.time.now() - ctx.lastInputAt >= INPUT_TIMEOUT_MS)
    {
        ctx.pinEntry.reset();
        Serial.println("[ALARM] Input timeout. Buffer cleared.");
    }

    char key = ctx.keyboard.readKey();
    if (key == IKeyboard::NO_KEY)
        return;

    ctx.lastInputAt = ctx.time.now(); // mark the key press timestamp

    // Digit
    if (key >= '0' && key <= '9')
    {
        ctx.pinEntry.addDigit(key);
        Serial.print("[ALARM] Digit: ");
        Serial.println(key);
    }

    // Delete
    else if (key == '*')
    {
        ctx.pinEntry.deleteLast();
        Serial.println("[ALARM] Deleted");
    }

    // Confirm: valid PIN clears alarm (only if source is PIN or IR)
    else if (key == '#' && ctx.pinEntry.enteredCount() >= PIN_LENGTH)
    {
        if (ctx.pinEntry.validate())
        {
            // AC-02: while blocked, any PIN attempt (even correct) is rejected.
            // Only admin unblock from frontend or auto-timeout can clear the block.
            if (ctx.bruteForce.isBlocked())
            {
                Serial.println("[ALARM] ❌ PIN is blocked. Unblock from frontend.");
                ctx.leds.failure();
                ctx.pinEntry.reset();
                return;
            }

            // Only accept PIN for PIN-sourced or IR-sourced alarms.
            // RFID-sourced alarms require an RFID card.
            const char* src = ctx.alarm.source();
            if (src != nullptr && strcmp(src, "RFID") == 0)
            {
                Serial.println("[ALARM] ❌ This alarm requires an RFID card to deactivate.");
                ctx.leds.failure();
                ctx.pinEntry.reset();
                return;
            }

            Serial.println("[ALARM] ✅ Correct PIN. Alarm cleared. Access NOT granted.");
            ctx.alarm.clear();
            ctx.api.dismissActiveAlarm();
            ctx.leds.success();
            ctx.pinEntry.reset();

            // Two-step access like RFID: first PIN clears alarm, second grants access.
            ctx.controller.transitionTo(ctx.controller.lockedState(), ctx);
        }
        else
        {
            Serial.println("[ALARM] ❌ Wrong PIN.");
            ctx.leds.failure();
            ctx.pinEntry.reset();
        }
    }
}

void AlarmState::exit(PinControllerContext& ctx)
{
    (void)ctx;
}
