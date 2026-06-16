#include "sensors/MagneticSensor.hpp"

void MagneticSensor::begin(uint8_t pin)
{
    _pin = pin;

    // INPUT_PULLUP: when the jumper/sensor is not connected,
    // the pin stays HIGH due to the internal resistor (safe state).
    // HIGH = closed (magnet near), LOW = open (magnet away).
    pinMode(_pin, INPUT_PULLUP);

    // Read initial value as reference
    _lastReading = digitalRead(_pin);
    _stableState = _lastReading;
    _lastDebounceAt = millis();
    _wasOpened = false;

    Serial.print("[SENSOR] Magnetic on GPIO");
    Serial.print(_pin);
    Serial.println(_stableState == HIGH ? " - OPEN" : " - CLOSED");
}

// ── update() ────────────────────────────────────────────────────────────────
// Called on every loop() iteration. Reads the pin and applies debounce.
//
// Debounce logic:
//   1. If the reading changes, reset a DEBOUNCE_MS (50ms) timer.
//   2. If the reading stays the same for 50ms, accept it as stable.
//   3. If the reading changes again before 50ms, the timer resets
//      (this filters noise and reed switch bounce).
//
// Additionally detects the CLOSED (HIGH) → OPEN (LOW) transition and
// sets the _wasOpened flag. It stays true until cleared with
// clearOpened(). This lets the main.cpp state machine know the door
// was opened, even if it's already closed by the time it checks.

void MagneticSensor::update()
{
    // Read the current pin value (HIGH or LOW)
    bool reading = digitalRead(_pin);

    // ── Reading changed: reset debounce timer ──
    // Not sure the change is real yet; wait for stability.
    if (reading != _lastReading)
    {
        _lastReading = reading;
        _lastDebounceAt = millis();
        return; // exit without changing _stableState yet
    }

    // ── Reading stable for DEBOUNCE_MS: accept it ──
    // Only enter here if the new value DIFFERS from the current
    // stable state (same value → nothing to update).
    if (reading != _stableState && (millis() - _lastDebounceAt) >= DEBOUNCE_MS)
    {
        bool wasClosed = _stableState == LOW;
        _stableState = reading;

        Serial.print("[SENSOR] Door: ");
        Serial.println(_stableState == HIGH ? "OPEN" : "CLOSED");

        // ── CLOSED → OPEN transition detection ──
        // If it was LOW and just went HIGH, the door opened (magnet near).
        // Set the _wasOpened flag.
        if (wasClosed && _stableState == HIGH)
        {
            _wasOpened = true;
            Serial.println("[SENSOR] Opened");
        }
        // The reverse transition (OPEN → CLOSED) does NOT set _wasOpened.
        // That is handled by the state checking isClosed() after a door-open cycle.
    }
}

// ── Query methods ────────────────────────────────────────────────────────────

bool MagneticSensor::isClosed() const
{
    return _stableState == LOW;
}
bool MagneticSensor::isOpen() const
{
    return _stableState == HIGH;
}

// wasOpened() stays true until main.cpp explicitly clears it with
// clearOpened(). Useful for the UNLOCKED cycle.
bool MagneticSensor::wasOpened() const
{
    return _wasOpened;
}
void MagneticSensor::clearOpened()
{
    _wasOpened = false;
}
