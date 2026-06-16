#ifndef RFID_STATE_HPP
#define RFID_STATE_HPP

// ── RfidState ──
// Abstract interface for the RFID state machine nodes.
// Each concrete state (IdleState, TimeWindowState, etc.) implements
// these three methods.
//
// Lifecycle:
//   1. enter()  → called ONCE when entering. Initializes timers, LEDs, etc.
//   2. handle() → called on EVERY loop iteration. Processes RFID, sensors, timeouts.
//   3. exit()   → called ONCE when leaving. Cleanup if needed.

class RfidControllerContext; // forward — see RfidControllerContext.hpp

class RfidState
{
public:
    virtual void enter(RfidControllerContext& ctx) = 0;
    virtual void handle(RfidControllerContext& ctx) = 0;
    virtual void exit(RfidControllerContext& ctx) = 0;
    virtual ~RfidState() = default;
};

#endif
