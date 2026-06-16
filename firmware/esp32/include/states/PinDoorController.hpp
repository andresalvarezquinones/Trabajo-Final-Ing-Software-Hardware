#ifndef PIN_DOOR_CONTROLLER_HPP
#define PIN_DOOR_CONTROLLER_HPP

#include "PinControllerContext.hpp"
#include "PinState.hpp"

// ── PinDoorController ──
// The State pattern context object. Owns the PIN state machine —
// all concrete states plus a pointer to the current one.
//
// Getters (lockedState(), pinOkState(), etc.) exist so that
// states themselves can reference each other when they need to
// transition. Example:
//   ctx.controller.transitionTo(ctx.controller.pinOkState(), ctx);

class PinDoorController
{
public:
    PinDoorController();
    ~PinDoorController();

    // Loop: delegate to the current state
    void handle(PinControllerContext& ctx);

    // State transition: exit() on the old, enter() on the new
    void transitionTo(PinState* next, PinControllerContext& ctx);

    // Getters (used by states to reference each other for transitions)
    PinState* lockedState() const
    {
        return _lockedState;
    }
    PinState* pinOkState() const
    {
        return _pinOkState;
    }
    PinState* unlockedState() const
    {
        return _unlockedState;
    }
    PinState* blockedState() const
    {
        return _blockedState;
    }
    PinState* alarmState() const
    {
        return _alarmState;
    }
    PinState* current() const
    {
        return _current;
    }

private:
    PinState* _current;

    // Owns all 5 states — they live for the controller's whole lifetime
    PinState* _lockedState;
    PinState* _pinOkState;
    PinState* _unlockedState;
    PinState* _blockedState;
    PinState* _alarmState;
};

#endif
