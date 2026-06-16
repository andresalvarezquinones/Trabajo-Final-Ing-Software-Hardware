#ifndef PIN_STATE_HPP
#define PIN_STATE_HPP

// ── PinState ──
// Abstract interface for the PIN state machine nodes.
// Each concrete state (LockedState, PinOkState, etc.) implements
// these three methods.
//
// State lifecycle:
//   1. enter()  → called ONCE when entering the state. Initializes timers,
//                  LEDs, resets buffers, etc.
//   2. handle() → called on EVERY loop iteration. Processes keys,
//                  sensors, timeouts, and decides whether to transition.
//   3. exit()   → called ONCE when leaving the state. Cleanup if needed.
//
// State pattern analogy:
//   PinDoorController = the remote control
//   PinState          = the button interface (all buttons share the same shape)
//   LockedState       = the "LOCKED" button that does specific things when pressed

class PinControllerContext; // forward declaration — see PinControllerContext.hpp

class PinState
{
public:
    virtual void enter(PinControllerContext& ctx) = 0;
    virtual void handle(PinControllerContext& ctx) = 0;
    virtual void exit(PinControllerContext& ctx) = 0;
    virtual ~PinState() = default;
};

#endif
