#ifndef MAGNETIC_SENSOR_HPP
#define MAGNETIC_SENSOR_HPP

#include <Arduino.h>

#include "interfaces/IMagneticSensor.hpp"

// Door magnetic sensor (reed switch).
// HIGH = open (magnet near the sensor)
// LOW  = closed (magnet away)
//
// Features:
//   - 50ms debounce to filter reed switch noise
//   - wasOpened() flag activates on CLOSED→OPEN transition
//     and stays true until cleared with clearOpened()
//
// The pin is configured as INPUT_PULLUP, so if the jumper/sensor
// is disconnected, the pin reads HIGH (safe state = open).

class MagneticSensor : public IMagneticSensor
{
public:
    static constexpr unsigned long DEBOUNCE_MS = 50;

    void begin(uint8_t pin);

    // Call on every loop: reads the pin, debounces, detects transitions
    void update();

    bool isClosed() const; // HIGH
    bool isOpen() const;   // LOW

    // Auto-activates on CLOSED→OPEN transition
    bool wasOpened() const;
    void clearOpened(); // manual reset

private:
    uint8_t _pin = 0;
    bool _lastReading = LOW; // last raw pin reading
    bool _stableState = LOW; // debounce-confirmed value
    unsigned long _lastDebounceAt = 0;

    bool _wasOpened = false; // true from open until clearOpened()
};

#endif // MAGNETIC_SENSOR_HPP
