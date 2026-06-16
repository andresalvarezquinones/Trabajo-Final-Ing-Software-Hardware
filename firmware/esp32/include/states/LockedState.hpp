#ifndef LOCKED_STATE_HPP
#define LOCKED_STATE_HPP

#include "PinState.hpp"

// ── LockedState ──
// The base system state: door closed, waiting for a PIN.
//
// Behaviour (identical to the old DoorState::LOCKED case):
//   - Accumulates digits (0-9) in PinEntry's buffer
//   - * deletes the last digit
//   - # validates the entered PIN
//     • Correct → success() + transition to PIN_OK
//     • Incorrect → failure() + recordFailure()
//   - If BruteForceGuard detects lockout → transition to BLOCKED
//   - If the sensor detects a forced door → trigger alarm

class LockedState : public PinState
{
public:
    void enter(PinControllerContext& ctx) override;
    void handle(PinControllerContext& ctx) override;
    void exit(PinControllerContext& ctx) override;
};

#endif
