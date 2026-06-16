#ifndef I_MAGNETIC_SENSOR_HPP
#define I_MAGNETIC_SENSOR_HPP

// Interface for the door magnetic sensor (reed switch).
//
// update() is called on every cycle to refresh state.
// isClosed() / isOpen() query the current state.
// wasOpened() detects the closed→opened transition (auto-clears
// with clearOpened()).
//
// States that use it: PIN_OK (detect opening), UNLOCKED (detect
// closure), LOCKED and BLOCKED (detect forced door → alarm).

class IMagneticSensor
{
public:
    virtual void update() = 0;
    virtual bool isClosed() const = 0;
    virtual bool isOpen() const = 0;
    virtual bool wasOpened() const = 0;
    virtual void clearOpened() = 0;
    virtual ~IMagneticSensor() = default;
};

#endif
