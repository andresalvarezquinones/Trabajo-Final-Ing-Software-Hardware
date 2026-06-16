#ifndef RFID_LOCKED_STATE_HPP
#define RFID_LOCKED_STATE_HPP

#include "states/RfidState.hpp"

class RfidLockedState : public RfidState
{
public:
    void enter(RfidControllerContext& ctx) override;
    void handle(RfidControllerContext& ctx) override;
    void exit(RfidControllerContext& ctx) override;
};

#endif
