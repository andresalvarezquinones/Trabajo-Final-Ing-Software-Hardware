#include "sensors/InfraredSensor.hpp"

// ── begin() ──────────────────────────────────────────────────────────────────

void InfraredSensor::begin(uint8_t pin)
{
    _pin = pin;

    // INPUT (no pullup) — the PIR sensor drives its own output.
    pinMode(_pin, INPUT);

    // Read initial value as reference
    _lastReading = digitalRead(_pin);
    _state = _lastReading;
    _wasTriggered = false;

    Serial.print("[IR] Infrared sensor on GPIO");
    Serial.print(_pin);
    Serial.println(_state == HIGH ? " - DETECTED" : " - CLEAR");

    // PIR needs ~60s to stabilise after power-on.
    // During warm-up the sensor can give false positives.
    _warmUpUntil = millis() + 60000;
    Serial.println("[IR] Warm-up: 60s (ignoring motion until stable)");
}

// ── update() ─────────────────────────────────────────────────────────────────
// Called on every loop() iteration. Reads the pin and detects transitions.
//
// The PIR sensor has its own hardware retrigger delay (~5 s minimum), so
// no software debounce is needed. We simply detect LOW->HIGH transitions.

void InfraredSensor::update()
{
    bool reading = digitalRead(_pin);

    // ── Warm-up period ──
    // During the first 60s after boot the PIR is unstable.
    // Keep internal state in sync with the pin but do NOT
    // publish transitions or set the triggered flag.
    if (millis() < _warmUpUntil)
    {
        _lastReading = reading;
        _state = reading;
        return;
    }

    // State changed: update and log
    if (reading != _state)
    {
        _state = reading;

        Serial.print("[IR] State: ");
        Serial.println(_state == HIGH ? "DETECTED" : "CLEAR");
    }

    // LOW->HIGH transition: motion detected
    if (reading != _lastReading && reading == HIGH)
    {
        _wasTriggered = true;
        Serial.println("[IR] Triggered");
    }

    _lastReading = reading;
}

// ── Query methods ──────────────────────────────────────────────────────────

bool InfraredSensor::isDetected() const
{
    return _state == HIGH;
}

bool InfraredSensor::wasTriggered() const
{
    return _wasTriggered;
}

void InfraredSensor::clearTriggered()
{
    _wasTriggered = false;
}
