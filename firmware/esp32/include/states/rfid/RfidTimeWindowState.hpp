#ifndef RFID_TIME_WINDOW_STATE_HPP
#define RFID_TIME_WINDOW_STATE_HPP

#include "states/RfidState.hpp"

class RfidTimeWindowState : public RfidState
{
public:
    void enter(RfidControllerContext& ctx) override;
    void handle(RfidControllerContext& ctx) override;
    void exit(RfidControllerContext& ctx) override;
};

#endif
