#ifndef I_LED_CONTROLLER_HPP
#define I_LED_CONTROLLER_HPP

// Interface for RGB LED control.
//
// States call success() when the PIN is correct,
// failure() when incorrect, alarm() on intrusion,
// idle() to return to rest state, and update() every
// loop cycle to handle blink timing.
//
// The real LedController uses digitalWrite() underneath.
// MockLedController only records which method was called.

class ILedController
{
public:
    virtual void success() = 0;
    virtual void failure() = 0;
    virtual void alarm() = 0; // red blink, green off (PIN alarm)
    virtual void idle() = 0;
    virtual void update() = 0;

    // Alarm-only blink: red blinks without touching green.
    // Used by RFID door so the green LED keeps showing door state.
    virtual void alarmBlinkOn() = 0;
    virtual void alarmBlinkOff() = 0;

    virtual ~ILedController() = default;
};

#endif
