#include <Arduino.h>

#include "states/LockedState.hpp"
#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/StateTiming.hpp"

// ── enter() ────────────────────────────────────────────────────────────────
// Every time we enter LOCKED: clear the buffer, solid red LED.
// Clean slate, waiting for someone to type a PIN.

void LockedState::enter(PinControllerContext& ctx)
{
    ctx.pinEntry.reset();
    ctx.leds.idle();
    ctx.sensor.clearOpened(); // to avoid noise from the jumpers

    // If the door is already open when entering LOCKED, trigger alarm.
    // Otherwise someone could be trapped inside without detection.
    if (ctx.sensor.isOpen())
    {
        ctx.alarm.trigger("PIN");
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "PIN");
        Serial.println("[PIN] ⚠ Door was open on entry! ALARM.");
    }

    Serial.println("[PIN] LOCKED. Enter PIN.");
}

// ── handle() ───────────────────────────────────────────────────────────────
// The heart of the state. Called on every loop cycle while in LOCKED.
//
// Flow (identical to the old LOCKED switch case):
//   1. Read key
//   2. If digit → accumulate
//   3. If * → delete last
//   4. If # → validate PIN
//      a. Correct → success(), transition to PIN_OK
//      b. Incorrect → failure(), recordFailure(), if lockout → BLOCKED
//   5. If forced door → trigger alarm
//   6. PIN polling and event flush (done by orchestrator before this)

void LockedState::handle(PinControllerContext& ctx)
{
    // ── Forced door (checked EVERY cycle, independent of key input) ──
    // If the magnetic sensor detects the door opened without a
    // valid PIN having been entered, it's an intrusion → ALARM.
    if (ctx.sensor.wasOpened())
    {
        ctx.alarm.trigger("PIN");
        ctx.sensor.clearOpened();
        ctx.api.postAccessEvent(false, "DOOR_FORCED", "PIN");
        Serial.println("[PIN] ⚠ Forced door detected! ALARM.");
        // The alarm doesn't change the PIN state automatically.
        // The orchestrator decides what to do when it detects
        // alarmManager.isActive().
    }

    // ── Input timeout: clear buffer after 10s of inactivity ──
    if (ctx.pinEntry.enteredCount() > 0 && ctx.time.now() - ctx.lastInputAt >= INPUT_TIMEOUT_MS)
    {
        ctx.pinEntry.reset();
        Serial.println("[PIN] Input timeout. Buffer cleared.");
    }

    // ── Key processing ──
    char key = ctx.keyboard.readKey();
    if (key == IKeyboard::NO_KEY)
        return;

    ctx.lastInputAt = ctx.time.now(); // mark the key press timestamp

    // Digit
    if (key >= '0' && key <= '9')
    {
        ctx.pinEntry.addDigit(key);
        Serial.print("[PIN] Digit: ");
        Serial.println(key);
    }

    // Delete
    else if (key == '*')
    {
        ctx.pinEntry.deleteLast();
        Serial.println("[PIN] Deleted");
    }

    // Confirm
    else if (key == '#')
    {
        if (ctx.pinEntry.enteredCount() < PIN_LENGTH)
            return; // not enough digits yet, ignore

        if (ctx.pinEntry.validate())
        {
            // ✅ Correct PIN: visual feedback, report to backend,
            // reset brute-force counter, unlock the door
            Serial.println("[PIN] ✅ PIN OK");
            ctx.leds.success();
            ctx.api.postAccessEvent(true, nullptr, "PIN");
            ctx.pinEntry.reset();
            ctx.bruteForce.reset();

            // The PIN_OK window starts now (duration from backend SecurityConfig)
            ctx.pinOkUntil = ctx.time.now() + ctx.postPinWindowMs;

            ctx.controller.transitionTo(ctx.controller.pinOkState(), ctx);
        }
        else
        {
            // ❌ Wrong PIN: visual feedback, report failure
            Serial.println("[PIN] ❌ PIN INCORRECT");
            ctx.leds.failure();
            ctx.api.postAccessEvent(false, "INVALID_PIN", "PIN");
            ctx.pinEntry.reset();

            // BruteForceGuard counts the failure. If it returns true,
            // the threshold was reached → block + alarm (RF-01.3).
            if (ctx.bruteForce.recordFailure())
            {
                ctx.alarm.trigger("PIN"); // RF-01.3: disparar alarma junto con bloqueo
                ctx.api.postAccessEvent(false, "BLOCKED", "PIN");
                ctx.leds.idle();
                ctx.blockedUntil = ctx.bruteForce.blockedUntilMs();
                ctx.controller.transitionTo(ctx.controller.blockedState(), ctx);
            }
            else
            {
                Serial.print("[PIN] Attempts remaining: ");
                Serial.println(ctx.bruteForce.remainingAttempts());
            }
        }
    }

    // Note: PIN polling and event flush are NOT done by the state.
    // SystemController handles them BEFORE calling handle(),
    // so they run in ALL states without duplicating code.
}

// ── exit() ────────────────────────────────────────────────────────────────
// Nothing special to clean up when leaving LOCKED.
// The PIN buffer was already reset after each validation.

void LockedState::exit(PinControllerContext& ctx)
{
    (void)ctx;
}
