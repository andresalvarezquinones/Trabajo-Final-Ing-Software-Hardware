#ifndef PIN_OK_STATE_HPP
#define PIN_OK_STATE_HPP

#include "PinState.hpp"

// ── PinOkState ──
// PIN was correct, waiting for the door to open.
//
// Behaviour:
//   - 30-second window to open the door
//   - If opened → transition to UNLOCKED
//   - If window expires → back to LOCKED
//
// Full implementation in DN-042.

class PinOkState : public PinState
{
public:
    void enter(PinControllerContext& ctx) override;
    void handle(PinControllerContext& ctx) override;
    void exit(PinControllerContext& ctx) override;
};

#endif
