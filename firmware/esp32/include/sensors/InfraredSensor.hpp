#pragma once

#include <Arduino.h>

#include "interfaces/IInfraredSensor.hpp"

// Passive infrared (PIR) motion sensor.
// Digital output: HIGH = motion detected, LOW = no motion.
//
// Features:
//   - Direct LOW->HIGH transition detection (no software debounce).
//     The PIR sensor's own retrigger delay (~5 s minimum) already
//     filters mechanical noise.
//   - wasTriggered() flag activates on LOW->HIGH transition
//     and stays true until cleared with clearTriggered()
//
// Hardware timing (calibration-dependent):
//   - The PIR sensor's own "delay" potentiometer should be set
//     to minimum (~5 seconds) so the output returns to LOW quickly,
//     allowing multiple distinct triggers to be counted.

class InfraredSensor : public IInfraredSensor
{
public:
    void begin(uint8_t pin) override;

    // Call on every loop(): reads the pin, detects transitions
    void update() override;

    bool isDetected() const override;   // current pin state
    bool wasTriggered() const override; // LOW->HIGH transition flag
    void clearTriggered() override;     // manual reset

private:
    uint8_t _pin = 0;
    bool _lastReading = LOW;
    bool _state = LOW;

    bool _wasTriggered = false;

    // Warm-up: ignore readings for 60s after boot (PIR needs time to stabilise)
    unsigned long _warmUpUntil = 0;
};
