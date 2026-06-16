#include "states/PinDoorController.hpp"
#include "states/AlarmState.hpp"
#include "states/BlockedState.hpp"
#include "states/LockedState.hpp"
#include "states/PinOkState.hpp"
#include "states/UnlockedState.hpp"

PinDoorController::PinDoorController()
{
    // Create states ONCE and keep them for the controller's entire
    // lifetime. This avoids dynamic allocations on every transition
    // (important on low-RAM embedded devices).
    _lockedState = new LockedState();
    _pinOkState = new PinOkState();
    _unlockedState = new UnlockedState();
    _blockedState = new BlockedState();
    _alarmState = new AlarmState();

    // Always start in LOCKED
    _current = _lockedState;
}

PinDoorController::~PinDoorController()
{
    delete _lockedState;
    delete _pinOkState;
    delete _unlockedState;
    delete _blockedState;
    delete _alarmState;
}

void PinDoorController::handle(PinControllerContext& ctx)
{
    _current->handle(ctx);
}

void PinDoorController::transitionTo(PinState* next, PinControllerContext& ctx)
{
    if (_current == next)
        return; // already there, nothing to do

    _current->exit(ctx);  // clean up previous state
    _current = next;      // switch to new one
    _current->enter(ctx); // initialise new one
}
