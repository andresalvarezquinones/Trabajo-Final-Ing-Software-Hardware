#ifndef BUZZER_HPP
#define BUZZER_HPP

#include "interfaces/IBuzzer.hpp"
#include <Arduino.h>

/// Passive buzzer implementation.
/// Uses tone() for non-blocking 2kHz sound.

class Buzzer : public IBuzzer
{
public:
    Buzzer(uint8_t pin);

    void begin() override;
    void turnOn() override;
    void turnOff() override;
    bool isActive() const override;

private:
    uint8_t _pin;
    bool _active = false;
};

#endif
