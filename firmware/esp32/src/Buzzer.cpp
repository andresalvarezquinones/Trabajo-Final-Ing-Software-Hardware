#include "Buzzer.hpp"

Buzzer::Buzzer(uint8_t pin)
    : _pin(pin)
{
}

void Buzzer::begin()
{
    pinMode(_pin, OUTPUT);
    digitalWrite(_pin, LOW);
    _active = false;
}

void Buzzer::turnOn()
{
    tone(_pin, 2000); // 2kHz for passive buzzer — non-blocking
    _active = true;
}

void Buzzer::turnOff()
{
    if (!_active)
        return; // avoid LEDC-not-initialized error on ESP32-S3
    noTone(_pin);
    _active = false;
}

bool Buzzer::isActive() const
{
    return _active;
}
