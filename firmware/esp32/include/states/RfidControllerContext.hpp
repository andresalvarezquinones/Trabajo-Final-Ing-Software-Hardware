#ifndef RFID_CONTROLLER_CONTEXT_HPP
#define RFID_CONTROLLER_CONTEXT_HPP

#include "interfaces/IAlarmManager.hpp"
#include "interfaces/IApiClient.hpp"
#include "interfaces/IBuzzer.hpp"
#include "interfaces/ILedController.hpp"
#include "interfaces/IMagneticSensor.hpp"
#include "interfaces/IRfidReader.hpp"
#include "interfaces/ITimeProvider.hpp"

#include <string>

// ── Timing constants ──
namespace RfidTiming
{
    constexpr unsigned long TIME_WINDOW_MS = 10 * 1000;       // 10s
    constexpr unsigned long OPEN_DURATION_MS = 4 * 60 * 1000; // 4min total (3min + 1min buzzer)
    constexpr unsigned long BUZZER_START_MS = 3 * 60 * 1000;  // 3min (buzzer starts after 3min)
    constexpr unsigned long DEBOUNCE_MS = 500;                // 500ms
} // namespace RfidTiming

// Forward declaration — avoids circular dependency
class RfidDoorController;

// ── RfidControllerContext ──
// The "bag" we pass to every RFID state so it can do its job.
// Holds references to all hardware interfaces + timing state.

struct RfidControllerContext
{
    // Reference to the owning controller (for transitions)
    RfidDoorController& controller;

    // Injected dependencies
    ITimeProvider& time;
    IRfidReader& rfidReader;
    ILedController& leds;
    IApiClient& api;
    IMagneticSensor& doorSensor;
    IBuzzer& buzzer;
    IAlarmManager& alarm;

    // ── Shared state variables ──
    unsigned long windowStartMs = 0; // when TIME_WINDOW started
    unsigned long openStartMs = 0;   // when OPEN_PHASE_1 started
    std::string lastUid = "";        // last UID read (for debounce)

    // ── Constructor ──
    RfidControllerContext(RfidDoorController& controller_,
                          ITimeProvider& time_,
                          IRfidReader& rfidReader_,
                          ILedController& leds_,
                          IApiClient& api_,
                          IMagneticSensor& doorSensor_,
                          IBuzzer& buzzer_,
                          IAlarmManager& alarm_)
        : controller(controller_)
        , time(time_)
        , rfidReader(rfidReader_)
        , leds(leds_)
        , api(api_)
        , doorSensor(doorSensor_)
        , buzzer(buzzer_)
        , alarm(alarm_)
    {
    }
};

#endif
