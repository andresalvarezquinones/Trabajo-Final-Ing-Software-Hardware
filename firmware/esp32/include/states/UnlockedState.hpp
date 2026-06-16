#ifndef UNLOCKED_STATE_HPP
#define UNLOCKED_STATE_HPP

#include "PinState.hpp"

// ── UnlockedState ──
// Door is open, waiting for it to close.
//
// Behaviour:
//   - Magnetic sensor monitors closure
//   - Auto-close after 30s
//   - When closed → back to LOCKED
//
// Full implementation in DN-043.

class UnlockedState : public PinState
{
public:
    void enter(PinControllerContext& ctx) override;
    void handle(PinControllerContext& ctx) override;
    void exit(PinControllerContext& ctx) override;
};

#endif
