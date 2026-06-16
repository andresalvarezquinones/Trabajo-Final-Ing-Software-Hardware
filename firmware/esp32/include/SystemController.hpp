#ifndef SYSTEM_CONTROLLER_HPP
#define SYSTEM_CONTROLLER_HPP

#include <Arduino.h>
#include <string>

#include "AlarmManager.hpp"
#include "ApiClient.hpp"
#include "BruteForceGuard.hpp"
#include "Buzzer.hpp"
#include "Keyboard.hpp"
#include "LedController.hpp"
#include "PinEntry.hpp"
#include "PinStorage.hpp"
#include "Rc522RfidReader.hpp"
#include "RealTimeProvider.hpp"
#include "sensors/InfraredSensor.hpp"
#include "sensors/MagneticSensor.hpp"
#include "states/PinControllerContext.hpp"
#include "states/PinDoorController.hpp"
#include "states/RfidControllerContext.hpp"
#include "states/RfidDoorController.hpp"
#include "states/StateTiming.hpp"

// ── Configuration constants ──────────────────────────────────────────────────

auto constexpr SERIAL_BAUD_RATE = 115200;
auto constexpr DELAY_LOOP_MS = 50;
auto constexpr DEFAULT_PIN = "1234";

// 4x3 matrix keypad pins
uint8_t const ROW_PINS[4] = {4, 5, 6, 7};
uint8_t const COL_PINS[3] = {15, 16, 17};

// Common-cathode LEDs: HIGH = on, LOW = off
uint8_t const LED_GREEN = 8;
uint8_t const LED_RED = 9;

// Door magnetic sensor (portón)
uint8_t const DOOR_SENSOR_PIN = 10;

// Counter door magnetic sensor (mostrador)
uint8_t const COUNTER_SENSOR_PIN = 47;

// RFID counter door LEDs (right header)
uint8_t const RFID_LED_GREEN = 42;
uint8_t const RFID_LED_RED = 1;

// Buzzer (active, right header)
uint8_t const BUZZER_PIN = 41;

// Infrared motion sensor (PIR, interior of deposit)
uint8_t const IR_SENSOR_PIN = 38;

// ── SystemController ──
//
// In charge of controlling everything

class SystemController
{
public:
    SystemController();

    void init();
    void loop();

private:
    // Owned objects (declaration order matters for constructor init)
    AlarmManager _alarmManager;
    RealTimeProvider _timeProvider;
    Keyboard _keypad;
    LedController _leds;
    PinEntry _pinEntry;
    ApiClient _api;
    PinStorage _pinStorage;
    MagneticSensor _sensor;
    InfraredSensor _irSensor;
    BruteForceGuard _bruteForceGuard;
    PinDoorController _pinDoor;
    SecurityConfig _securityConfig;

    // ── RFID counter door ──
    LedController _rfidLeds;
    Rc522RfidReader _rfidReader;
    MagneticSensor _rfidSensor;
    Buzzer _buzzer;
    RfidDoorController _rfidDoor;

    // Context — references to all above, must be declared last
    PinControllerContext _ctx;
    RfidControllerContext _rfidCtx;

    // ── IR motion detection ──
    // 3 pulses within 30 seconds with all doors closed triggers alarm
    inline static constexpr int IR_ALARM_THRESHOLD = 3;
    inline static constexpr unsigned long IR_WINDOW_MS = 30000;
    int _irPulseCount = 0;
    unsigned long _irWindowStart = 0;

    // ── WiFi retry backoff ──
    // Same backoff steps as ApiClient (5s → 30s → 60s → 5min)
    inline static constexpr unsigned long WIFI_BACKOFF_MS[] = {5000, 30000, 60000, 300000};
    inline static constexpr int WIFI_BACKOFF_COUNT = 4;
    int _wifiBackoffStep = 0;
    unsigned long _lastWiFiRetry = 0;
    bool _wifiConnected = false;

    // ── Alarm sync polling ──
    // Periodically checks the backend to see if the alarm was dismissed
    // from the frontend UI.
    inline static constexpr unsigned long ALARM_SYNC_POLL_MS = 3000;
    unsigned long _lastAlarmSyncPoll = 0;

    // Tracks previous alarm state so we can detect deactivation
    // even when the PIN door has already transitioned out of AlarmState.
    bool _alarmWasActive = false;

    // ── PIN status polling ──
    // Polls GET /api/pin/status every 5s while blocked to detect
    // manual unblock from the frontend (admin action).
    inline static constexpr unsigned long PIN_STATUS_POLL_MS = 5000;
    unsigned long _lastPinStatusPoll = 0;
};

#endif
