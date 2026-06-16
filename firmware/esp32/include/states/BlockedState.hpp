#ifndef BLOCKED_STATE_HPP
#define BLOCKED_STATE_HPP

#include "PinState.hpp"

// ── BlockedState ──
// Brute force detected: keypad locked for 15 minutes.
//
// Behaviour:
//   - Completely ignores the keypad
//   - 15-minute timer
//   - Admin unblock polling every 60s
//   - If timer expires or admin unblocks → back to LOCKED
//   - Forced door → alarm
//
// Full implementation in DN-044.

class BlockedState : public PinState
{
public:
    void enter(PinControllerContext& ctx) override;
    void handle(PinControllerContext& ctx) override;
    void exit(PinControllerContext& ctx) override;
};

#endif
