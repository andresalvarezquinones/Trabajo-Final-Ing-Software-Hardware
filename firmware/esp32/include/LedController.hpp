#ifndef LED_CONTROLLER_HPP
#define LED_CONTROLLER_HPP

#include <Arduino.h>

#include "interfaces/ILedController.hpp"

class LedController : public ILedController
{
public:
    static constexpr unsigned long BLINK_DURATION_MS = 3000;
    static constexpr unsigned long BLINK_INTERVAL_MS = 300;

    LedController(uint8_t greenPin, uint8_t redPin);

    void begin();   // red steady on boot
    void success(); // green steady
    void failure(); // red blinks for 3s
    void alarm();   // red blink + green off (PIN alarm)
    void idle();    // back to red steady
    void update();  // call on every loop (blink timing)

    // Alarm-only blink: red blinks, green stays as-is (RFID alarm)
    void alarmBlinkOn() override;
    void alarmBlinkOff() override;

private:
    uint8_t _greenPin;
    uint8_t _redPin;

    bool _blinking = false;       // failure blink (3s timeout)
    bool _alarmBlinking = false;  // alarm blink (infinite, until dismissed)
    bool _doorAccessible = false; // last door state: true = success(), false = idle()
    unsigned long _blinkStartedAt = 0;
    bool _redState = false;
    unsigned long _lastBlinkToggle = 0;
};

#endif // LED_CONTROLLER_HPP
