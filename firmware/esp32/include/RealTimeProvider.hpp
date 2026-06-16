#ifndef REAL_TIME_PROVIDER_HPP
#define REAL_TIME_PROVIDER_HPP

#include "interfaces/ITimeProvider.hpp"
#include <Arduino.h>

// ── RealTimeProvider ──
// Wraps millis() behind ITimeProvider so that states never call
// millis() directly. In tests a mock replaces this.
//
// Why not just call millis() in the states? Two reasons:
//   1. Direct Arduino calls prevent compiling for native test
//      (Arduino.h doesn't exist in the test environment).
//   2. ITimeProvider lets us inject a deterministic clock in tests
//      (e.g. "advance by 31s" instead of waiting 31 real seconds).

class RealTimeProvider : public ITimeProvider
{
public:
    unsigned long now() override
    {
        return millis();
    }
};

#endif
