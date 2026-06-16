#ifndef MOCK_CONTEXT_HPP
#define MOCK_CONTEXT_HPP

#include <gtest/gtest.h>
#include <string>

#include "interfaces/IBuzzer.hpp"
#include "interfaces/IRfidReader.hpp"
#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"

// ── MockKeyboard ───────────────────────────────────────────────────────────
// Returns characters from a C string, one per readKey() call.
// When the string is exhausted, returns IKeyboard::NO_KEY.

class MockKeyboard : public IKeyboard
{
    const char* _seq;
    int _pos;

public:
    MockKeyboard(const char* keySequence = "")
        : _seq(keySequence)
        , _pos(0)
    {
    }

    char readKey() override
    {
        if (!_seq || _seq[_pos] == '\0')
            return IKeyboard::NO_KEY;
        return _seq[_pos++];
    }

    void resetSequence(const char* seq)
    {
        _seq = seq;
        _pos = 0;
    }
};

// ── MockLedController ──────────────────────────────────────────────────────
// Tracks the last method called for test assertions.

class MockLedController : public ILedController
{
    std::string _lastCall = "none";

public:
    void success() override
    {
        _lastCall = "success";
    }
    void failure() override
    {
        _lastCall = "failure";
    }
    void alarm() override
    {
        _lastCall = "alarm";
    }
    void alarmBlinkOn() override
    {
        _lastCall = "alarmBlinkOn";
    }
    void alarmBlinkOff() override
    {
        _lastCall = "alarmBlinkOff";
    }
    void idle() override
    {
        _lastCall = "idle";
    }
    void update() override {}

    bool hasCalledSuccess() const
    {
        return _lastCall == "success";
    }
    bool hasCalledFailure() const
    {
        return _lastCall == "failure";
    }
    bool hasCalledAlarm() const
    {
        return _lastCall == "alarm";
    }
    bool hasCalledIdle() const
    {
        return _lastCall == "idle";
    }

    void resetCallLog()
    {
        _lastCall = "none";
    }
};

// ── MockMagneticSensor ─────────────────────────────────────────────────────
// Simulates the door reed switch.

class MockMagneticSensor : public IMagneticSensor
{
    bool _isOpen;
    mutable bool _wasOpened;

public:
    MockMagneticSensor(bool isInitiallyOpen = false)
        : _isOpen(isInitiallyOpen)
        , _wasOpened(false)
    {
    }

    void update() override {}
    bool isClosed() const override
    {
        return !_isOpen;
    }
    bool isOpen() const override
    {
        return _isOpen;
    }

    // wasOpened() auto-clears on read, like a hardware interrupt register.
    bool wasOpened() const override
    {
        bool result = _wasOpened;
        _wasOpened = false;
        return result;
    }

    void clearOpened() override
    {
        _wasOpened = false;
    }

    // Test control
    void setWasOpened(bool v)
    {
        _wasOpened = v;
    }
    void setOpen(bool v)
    {
        _isOpen = v;
    }
};

// ── MockPinEntry ───────────────────────────────────────────────────────────
// Simulates PIN entry buffer.

class MockPinEntry : public IPinEntry
{
    bool _validateResult;
    int _digitCount;
    std::string _buffer;
    std::string _storedPin;

public:
    MockPinEntry(bool validateResult = false)
        : _validateResult(validateResult)
        , _digitCount(0)
    {
    }

    void addDigit(char digit) override
    {
        _digitCount++;
        _buffer += digit;
    }

    void deleteLast() override
    {
        if (_digitCount > 0)
        {
            _digitCount--;
            _buffer.pop_back();
        }
    }

    bool validate() override
    {
        return _validateResult;
    }

    void reset() override
    {
        _digitCount = 0;
        _buffer.clear();
    }

    int enteredCount() const override
    {
        return _digitCount;
    }

    void setStoredPin(const std::string& pin) override
    {
        _storedPin = pin;
    }

    // Test control
    void setValidateResult(bool v)
    {
        _validateResult = v;
    }
};

// ── MockApiClient ──────────────────────────────────────────────────────────
// No-op mock for backend communication.

class MockApiClient : public IApiClient
{
    bool _rfidValid = true;
    bool _backendAlarmActive = true;

public:
    std::string pollPin() override
    {
        return "";
    }
    bool postAccessEvent(bool, const char*, const char* = "PIN") override
    {
        return true;
    }
    void flushPendingEvents() override {}

    bool validateRfid(const std::string&, const std::string&) override
    {
        return _rfidValid;
    }

    PinStatus fetchPinStatus() override
    {
        return {false, 0};
    }

    bool postIrEvent(int, bool, const char*) override
    {
        return true;
    }

    void dismissActiveAlarm() override {}

    bool isBackendAlarmActive() override
    {
        return _backendAlarmActive;
    }

    // Test control
    void setRfidValid(bool v)
    {
        _rfidValid = v;
    }
};

// ── MockAlarmManager ───────────────────────────────────────────────────────
// Tracks trigger/clear for test assertions.

class MockAlarmManager : public IAlarmManager
{
    bool _active = false;
    bool _wasTriggered = false;
    bool _wasCleared = false;
    const char* _source = nullptr;

public:
    bool isActive() const override
    {
        return _active;
    }
    void trigger(const char* source) override
    {
        _active = true;
        _wasTriggered = true;
        _source = source;
    }
    void clear() override
    {
        _active = false;
        _wasCleared = true;
        _source = nullptr;
    }
    void checkTimeout() override
    {
        // no-op for tests
    }
    const char* source() const override
    {
        return _source;
    }

    // Test assertions
    bool wasTriggered() const
    {
        return _wasTriggered;
    }
    bool wasCleared() const
    {
        return _wasCleared;
    }
};

// ── MockBruteForceGuard ────────────────────────────────────────────────────
// Simulates the brute-force detector behaviour.

class MockBruteForceGuard : public IBruteForceGuard
{
    bool _isBlocked;
    bool _recordFailureResult;
    unsigned long _blockedUntilMs;
    int _remainingAttempts;
    int _failureCount;

public:
    MockBruteForceGuard(bool isBlocked = false,
                        bool recordFailureResult = false,
                        unsigned long blockedUntilMs = 0,
                        int remainingAttempts = 3)
        : _isBlocked(isBlocked)
        , _recordFailureResult(recordFailureResult)
        , _blockedUntilMs(blockedUntilMs)
        , _remainingAttempts(remainingAttempts)
        , _failureCount(0)
    {
    }

    bool recordFailure() override
    {
        _failureCount++;
        return _recordFailureResult;
    }

    bool isBlocked() const override
    {
        return _isBlocked;
    }
    void reset() override
    {
        _isBlocked = false;
        _recordFailureResult = false;
        _blockedUntilMs = 0;
        _remainingAttempts = 3;
        _failureCount = 0;
    }

    unsigned long blockedUntilMs() const override
    {
        return _blockedUntilMs;
    }
    int remainingAttempts() const override
    {
        return _remainingAttempts;
    }

    // Test control
    void setBlocked(bool v)
    {
        _isBlocked = v;
    }
    void setThresholdReached(bool v)
    {
        _recordFailureResult = v;
    }
    int failureCount() const
    {
        return _failureCount;
    }
};

// ── MockTimeProvider ───────────────────────────────────────────────────────
// Simulates millis()-based time.

class MockTimeProvider : public ITimeProvider
{
    unsigned long _now;

public:
    MockTimeProvider(unsigned long initialNow = 0)
        : _now(initialNow)
    {
    }

    unsigned long now() override
    {
        return _now;
    }

    // Test control
    void advance(unsigned long ms)
    {
        _now += ms;
    }
    void setNow(unsigned long v)
    {
        _now = v;
    }
};

// ── MockRfidReader ─────────────────────────────────────────────────────────
// Simulates RFID card detection.

class MockRfidReader : public IRfidReader
{
    bool _cardPresent = false;
    std::string _uid;

public:
    void begin() override {}
    bool isCardPresent() override
    {
        return _cardPresent;
    }
    std::string readUid() override
    {
        _cardPresent = false; // auto-clear after read
        return _uid;
    }
    void setDebounceMs(unsigned long) override {}

    // Test control
    void setCardPresent(bool v)
    {
        _cardPresent = v;
    }
    void setUid(const std::string& uid)
    {
        _uid = uid;
    }
};

// ── MockBuzzer ─────────────────────────────────────────────────────────────
// Tracks whether the buzzer was turned on/off.

class MockBuzzer : public IBuzzer
{
    bool _active = false;
    bool _turnedOn = false;
    bool _turnedOff = false;

public:
    void begin() override {}
    void turnOn() override
    {
        _active = true;
        _turnedOn = true;
    }
    void turnOff() override
    {
        _active = false;
        _turnedOff = true;
    }
    bool isActive() const override
    {
        return _active;
    }

    // Test assertions
    bool wasTurnedOn() const
    {
        return _turnedOn;
    }
    bool wasTurnedOff() const
    {
        return _turnedOff;
    }
    void reset()
    {
        _turnedOn = false;
        _turnedOff = false;
    }
};

// ── StateTestFixture ───────────────────────────────────────────────────────
// Wires all mocks into a PinDoorController + PinControllerContext.
//
// Declaration order is critical: C++ initialises members in declaration order,
// so PinDoorController must come before PinControllerContext.

struct StateTestFixture : testing::Test
{
    MockTimeProvider time;
    MockKeyboard keySeq;
    MockLedController leds;
    MockMagneticSensor sensor;
    MockPinEntry pinEntry;
    MockApiClient api;
    MockAlarmManager alarm;
    MockBruteForceGuard bruteForce;

    PinDoorController controller;
    PinControllerContext ctx;

    StateTestFixture()
        : time(0)
        , keySeq("")
        , sensor(false)
        , pinEntry(false)
        , bruteForce(false, false)
        , ctx(controller, time, keySeq, leds, api, sensor, bruteForce, pinEntry, alarm)
    {
    }

    void transitionTo(PinState* state)
    {
        controller.transitionTo(state, ctx);
    }
    void enter(PinState* state)
    {
        state->enter(ctx);
    }
    void handle()
    {
        controller.handle(ctx);
    }
};

// ── RfidStateTestFixture ─────────────────────────────────────────────────
// Wires all mocks into a RfidDoorController + RfidControllerContext.

struct RfidStateTestFixture : testing::Test
{
    MockTimeProvider time;
    MockRfidReader rfidReader;
    MockLedController leds;
    MockApiClient api;
    MockMagneticSensor doorSensor;
    MockBuzzer buzzer;
    MockAlarmManager alarm;

    RfidDoorController controller;
    RfidControllerContext ctx;

    RfidStateTestFixture()
        : time(0)
        , doorSensor(false)
        , ctx(controller, time, rfidReader, leds, api, doorSensor, buzzer, alarm)
    {
    }

    void transitionTo(RfidState* state)
    {
        controller.transitionTo(state, ctx);
    }
    void enter(RfidState* state)
    {
        state->enter(ctx);
    }
    void handle()
    {
        controller.handle(ctx);
    }
};

#endif // MOCK_CONTEXT_HPP
