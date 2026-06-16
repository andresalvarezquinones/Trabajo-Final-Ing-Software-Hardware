#include "LedController.hpp"

LedController::LedController(uint8_t greenPin, uint8_t redPin)
    : _greenPin(greenPin)
    , _redPin(redPin)
{
}

void LedController::begin()
{
    pinMode(_greenPin, OUTPUT);
    pinMode(_redPin, OUTPUT);

    // Boot: door locked (green off, red on), no alarm.
    _doorAccessible = false;
    digitalWrite(_greenPin, LOW);
    digitalWrite(_redPin, HIGH);
}

void LedController::success()
{
    // Door accessible: green on, red off.
    _doorAccessible = true;
    digitalWrite(_greenPin, HIGH);
    digitalWrite(_redPin, LOW);
    _blinking = false; // stop failure blink; alarm blink survives via _alarmBlinking
}

void LedController::idle()
{
    // Door locked: green off, red on.
    _doorAccessible = false;
    digitalWrite(_greenPin, LOW);
    digitalWrite(_redPin, HIGH);
    _blinking = false; // stop failure blink; alarm blink survives via _alarmBlinking
}

void LedController::failure()
{
    // Wrong PIN: green off (locked), start red blink 3s.
    digitalWrite(_greenPin, LOW);
    _blinking = true;
    _redState = true;
    digitalWrite(_redPin, HIGH);
    _blinkStartedAt = millis();
    _lastBlinkToggle = millis();
}

void LedController::alarm()
{
    // Legacy: red blink infinite, green off. Prefer alarmBlinkOn().
    digitalWrite(_greenPin, LOW);
    _blinking = true;
    _redState = true;
    digitalWrite(_redPin, HIGH);
    _blinkStartedAt = 0;
    _lastBlinkToggle = millis();
}

void LedController::alarmBlinkOn()
{
    // Red blink, green untouched.
    _alarmBlinking = true;
    _redState = true;
    digitalWrite(_redPin, HIGH);
    _blinkStartedAt = 0;
    _lastBlinkToggle = millis();
}

void LedController::alarmBlinkOff()
{
    // Stop alarm blink, restore red to door state.
    _alarmBlinking = false;
    digitalWrite(_redPin, _doorAccessible ? LOW : HIGH);
}

// ── update() ────────────────────────────────────────────────────────────────
// Called on EVERY loop() iteration. Handles red LED blink timing on failure.
//
// Blink lasts 3 seconds (BLINK_DURATION_MS = 3000).
// During that time, the red LED toggles every 300ms
// (BLINK_INTERVAL_MS), creating a flashing effect.
//
// After 3 seconds, the LED goes back to steady red and _blinking
// is set to false so this logic stops until the next failure.
//
// IMPORTANT: without this function in loop(), the LED would never
// stop blinking — it would be stuck at the last toggle state.

void LedController::update()
{
    // Neither failure blink nor alarm blink active? Nothing to do.
    if (!_blinking && !_alarmBlinking)
        return;

    unsigned long now = millis();

    // Failure blink (3s timeout): check expiry
    if (_blinking && _blinkStartedAt > 0)
    {
        if (now - _blinkStartedAt >= BLINK_DURATION_MS)
        {
            _blinking = false;
            digitalWrite(_redPin, _doorAccessible ? LOW : HIGH);
            return;
        }
    }

    // Alarm blink (_blinkStartedAt == 0) or failure blink still active:
    // toggle red LED every 300ms.
    if (now - _lastBlinkToggle >= BLINK_INTERVAL_MS)
    {
        _redState = !_redState;
        digitalWrite(_redPin, _redState ? HIGH : LOW);
        _lastBlinkToggle = now;
    }
}
