#ifndef IBUZZER_HPP
#define IBUZZER_HPP

// ── IBuzzer ──
// Abstract interface for a buzzer (piezo or magnetic).
// Used by the RFID state machine to signal the 1-minute warning
// before auto-locking the counter door.
//
// ST-004 provides the concrete implementation.

class IBuzzer
{
public:
    virtual ~IBuzzer() = default;

    virtual void begin() = 0;   // initialise hardware
    virtual void turnOn() = 0;  // start buzzing
    virtual void turnOff() = 0; // stop buzzing
    virtual bool isActive() const = 0;
};

#endif
