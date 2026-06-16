#pragma once

#include <Arduino.h>

class IInfraredSensor
{
public:
    virtual void begin(uint8_t pin) = 0;
    virtual void update() = 0;
    virtual bool isDetected() const = 0;
    virtual bool wasTriggered() const = 0;
    virtual void clearTriggered() = 0;
};
