#ifndef PIN_CONTROLLER_CONTEXT_HPP
#define PIN_CONTROLLER_CONTEXT_HPP

#include "interfaces/IAlarmManager.hpp"
#include "interfaces/IApiClient.hpp"
#include "interfaces/IBruteForceGuard.hpp"
#include "interfaces/IKeyboard.hpp"
#include "interfaces/ILedController.hpp"
#include "interfaces/IMagneticSensor.hpp"
#include "interfaces/IPinEntry.hpp"
#include "interfaces/ITimeProvider.hpp"

// Forward declaration — avoids circular dependency:
//   PinControllerContext needs PinDoorController&
//   PinDoorController includes PinControllerContext
class PinDoorController;

// ── PinControllerContext ──
// The "bag" we pass to every state so it can do its job.
//
// Before the refactor all of these were globals in main.cpp.
// Now they're grouped in a struct that travels by reference.
//
// States use interfaces, not concrete classes. That lets us pass
// mocks in tests and compile everything on the native PC.
//
// Besides injected dependencies, the context also holds:
//   - controller: reference to the owning PinDoorController (for transitions)
//   - State variables (pinOkUntil, blockedUntil, lastInputAt)
//     that used to be loose globals in main.cpp

struct PinControllerContext
{
    // Reference to the owning controller
    // Lets a state call transitionTo() when it needs to
    // change to another state. E.g. LockedState detects valid PIN →
    // ctx.controller.transitionTo(pinOkState, ctx).
    PinDoorController& controller;

    // Injected dependencies
    ITimeProvider& time;
    IKeyboard& keyboard;
    ILedController& leds;
    IApiClient& api;
    IMagneticSensor& sensor;
    IBruteForceGuard& bruteForce;
    IPinEntry& pinEntry;
    IAlarmManager& alarm;

    // Shared state variables between states
    unsigned long pinOkUntil;      // when the PIN_OK window expires (ms)
    unsigned long unlockedUntil;   // when the auto-close timer expires (ms)
    unsigned long blockedUntil;    // when the blocking period expires (ms)
    unsigned long lastInputAt;     // timestamp of the last key press (for input timeout)
    unsigned long postPinWindowMs; // how long the PIN_OK window lasts (ms), from backend SecurityConfig
    // has the door been opened since we entered? — handled via IMagneticSensor.wasOpened()

    // Constructor (C++17: default member initializers break aggregate init,
    // so we need an explicit one)
    PinControllerContext(PinDoorController& controller_,
                         ITimeProvider& time_,
                         IKeyboard& keyboard_,
                         ILedController& leds_,
                         IApiClient& api_,
                         IMagneticSensor& sensor_,
                         IBruteForceGuard& bruteForce_,
                         IPinEntry& pinEntry_,
                         IAlarmManager& alarm_)
        : controller(controller_)
        , time(time_)
        , keyboard(keyboard_)
        , leds(leds_)
        , api(api_)
        , sensor(sensor_)
        , bruteForce(bruteForce_)
        , pinEntry(pinEntry_)
        , alarm(alarm_)
        , pinOkUntil(0)
        , unlockedUntil(0)
        , blockedUntil(0)
        , lastInputAt(0)
        , postPinWindowMs(30000) // default 30s, backend puede sobreescribirlo
    {
    }
};

#endif
