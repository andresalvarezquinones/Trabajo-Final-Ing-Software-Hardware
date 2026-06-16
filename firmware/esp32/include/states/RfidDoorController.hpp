#ifndef RFID_DOOR_CONTROLLER_HPP
#define RFID_DOOR_CONTROLLER_HPP

#include "RfidState.hpp"

// ── RfidDoorController ──
// The State pattern context for the RFID (counter) door.
// Owns all 5 states and delegates to the current one.

class RfidDoorController
{
public:
    RfidDoorController();
    ~RfidDoorController();

    // Loop: delegate to the current state
    void handle(RfidControllerContext& ctx);

    // State transition: exit() on the old, enter() on the new
    void transitionTo(RfidState* next, RfidControllerContext& ctx);

    // Getters (used by states to reference each other for transitions)
    RfidState* idleState() const
    {
        return _idleState;
    }
    RfidState* timeWindowState() const
    {
        return _timeWindowState;
    }
    RfidState* openPhase1State() const
    {
        return _openPhase1State;
    }
    RfidState* openPhase2State() const
    {
        return _openPhase2State;
    }
    RfidState* lockedState() const
    {
        return _lockedState;
    }
    RfidState* current() const
    {
        return _current;
    }

    // True when the door is "unlocked" (window open, or physically open)
    bool isUnlocked() const;

private:
    RfidState* _current;

    RfidState* _idleState;
    RfidState* _timeWindowState;
    RfidState* _openPhase1State;
    RfidState* _openPhase2State;
    RfidState* _lockedState;
};

#endif
