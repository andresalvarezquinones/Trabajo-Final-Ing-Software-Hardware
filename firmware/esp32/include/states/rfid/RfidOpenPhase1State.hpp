#ifndef RFID_OPEN_PHASE_1_STATE_HPP
#define RFID_OPEN_PHASE_1_STATE_HPP

#include "states/RfidState.hpp"

class RfidOpenPhase1State : public RfidState
{
public:
    void enter(RfidControllerContext& ctx) override;
    void handle(RfidControllerContext& ctx) override;
    void exit(RfidControllerContext& ctx) override;
};

#endif
