#include "states/RfidDoorController.hpp"

#include "states/rfid/RfidIdleState.hpp"
#include "states/rfid/RfidLockedState.hpp"
#include "states/rfid/RfidOpenPhase1State.hpp"
#include "states/rfid/RfidOpenPhase2State.hpp"
#include "states/rfid/RfidTimeWindowState.hpp"

RfidDoorController::RfidDoorController()
{
    _idleState = new RfidIdleState();
    _timeWindowState = new RfidTimeWindowState();
    _openPhase1State = new RfidOpenPhase1State();
    _openPhase2State = new RfidOpenPhase2State();
    _lockedState = new RfidLockedState();

    // Always start IDLE
    _current = _idleState;
}

RfidDoorController::~RfidDoorController()
{
    delete _idleState;
    _idleState = nullptr;
    delete _timeWindowState;
    _timeWindowState = nullptr;
    delete _openPhase1State;
    _openPhase1State = nullptr;
    delete _openPhase2State;
    _openPhase2State = nullptr;
    delete _lockedState;
    _lockedState = nullptr;
    _current = nullptr;
}

void RfidDoorController::handle(RfidControllerContext& ctx)
{
    _current->handle(ctx);
}

void RfidDoorController::transitionTo(RfidState* next, RfidControllerContext& ctx)
{
    if (_current == next)
        return;

    _current->exit(ctx);
    _current = next;
    _current->enter(ctx);
}

bool RfidDoorController::isUnlocked() const
{
    return _current == _timeWindowState || _current == _openPhase1State || _current == _openPhase2State;
}
