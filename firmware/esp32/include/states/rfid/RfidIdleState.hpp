#ifndef RFID_IDLE_STATE_HPP
#define RFID_IDLE_STATE_HPP

#include "states/RfidState.hpp"

class RfidIdleState : public RfidState
{
public:
    void enter(RfidControllerContext& ctx) override;
    void handle(RfidControllerContext& ctx) override;
    void exit(RfidControllerContext& ctx) override;
};

#endif
