#ifndef ALARM_STATE_HPP
#define ALARM_STATE_HPP

#include "PinState.hpp"

// ── AlarmState ──
// Alarm active: red LED blinking at 1Hz, waiting for PIN or admin.
//
// Behaviour:
//   - Infinite red LED blink (1Hz)
//   - Accepts PIN entry to deactivate
//   - Valid PIN → deactivates alarm, returns to previous state
//   - Admin unblock via polling → deactivates alarm
//
// Full implementation in DN-045.

class AlarmState : public PinState
{
public:
    void enter(PinControllerContext& ctx) override;
    void handle(PinControllerContext& ctx) override;
    void exit(PinControllerContext& ctx) override;
};

#endif
