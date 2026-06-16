#include "SystemController.hpp"

// ── WiFi and backend constants ───────────────────────────────────────────────
// These are injected at compile time via platformio.ini build_flags.
// Each developer sets their own credentials in their local platformio.ini.
//
// Example (in platformio.ini):
//   build_flags =
//       -D WIFI_SSID='"MyNetwork"'
//       -D WIFI_PASS='"myPassword"'
//       -D BACKEND_HOST='"192.168.1.100"'
//
// NOTE: Single quotes around the double-quoted string prevent the shell from
// stripping the quotes, and the C preprocessor sees the value as a string
// literal.

#ifndef WIFI_SSID
#error "WIFI_SSID must be defined via build_flags in platformio.ini"
#endif

#ifndef WIFI_PASS
#error "WIFI_PASS must be defined via build_flags in platformio.ini"
#endif

#ifndef BACKEND_HOST
#error "BACKEND_HOST must be defined via build_flags in platformio.ini"
#endif

#ifndef BACKEND_PORT
#error "BACKEND_PORT must be defined via build_flags in platformio.ini"
#endif

// ═════════════════════════════════════════════════════════════════════════════
//  Constructor
// ═════════════════════════════════════════════════════════════════════════════

SystemController::SystemController()
    : _keypad(ROW_PINS, COL_PINS)
    , _leds(LED_GREEN, LED_RED)
    , _pinEntry(PIN_LENGTH)
    , _api(BACKEND_HOST, BACKEND_PORT)
    , _rfidLeds(RFID_LED_GREEN, RFID_LED_RED)
    , _buzzer(BUZZER_PIN)
    , _ctx(_pinDoor, _timeProvider, _keypad, _leds, _api, _sensor, _bruteForceGuard, _pinEntry, _alarmManager)
    , _rfidCtx(_rfidDoor, _timeProvider, _rfidReader, _rfidLeds, _api, _rfidSensor, _buzzer, _alarmManager)
{
}

// ═════════════════════════════════════════════════════════════════════════════
//  init()
// ═════════════════════════════════════════════════════════════════════════════

void SystemController::init()
{
    Serial.begin(SERIAL_BAUD_RATE);

    // Initialize modules in order
    _leds.begin();
    _rfidLeds.begin();
    _pinStorage.begin();
    _sensor.begin(DOOR_SENSOR_PIN);
    _rfidReader.begin();
    _rfidSensor.begin(COUNTER_SENSOR_PIN);
    _buzzer.begin();
    // _irSensor.begin(IR_SENSOR_PIN);  // DISABLED — testing PIN + RFID first

    // Load PIN from NVS
    std::string pin = _pinStorage.loadPin(DEFAULT_PIN);
    _pinEntry.setStoredPin(pin);
    Serial.println("[PIN] PIN loaded: " + String(pin.c_str()));

    delay(1000);

    // ── WiFi connection ──
    Serial.print("[WiFi] Connecting to ");
    Serial.print(WIFI_SSID);
    WiFi.begin(WIFI_SSID, WIFI_PASS);

    for (int i = 0; i < 20 && WiFi.status() != WL_CONNECTED; i++)
    {
        delay(500);
        Serial.print(".");
    }

    if (WiFi.status() == WL_CONNECTED)
    {
        _wifiConnected = true;
        Serial.println();
        Serial.print("[WiFi] Connected! IP: ");
        Serial.println(WiFi.localIP());

        _securityConfig = _api.fetchSecurityConfig();

        _ctx.postPinWindowMs = static_cast<unsigned long>(_securityConfig.postPinWindowSeconds) * 1000;

        _bruteForceGuard.configure(_securityConfig.maxAttempts,
                                   static_cast<unsigned long>(_securityConfig.windowSeconds) * 1000,
                                   static_cast<unsigned long>(_securityConfig.blockMinutes) * 60000);

        Serial.print("[PIN] Brute-force guard: ");
        Serial.print(_securityConfig.maxAttempts);
        Serial.print(" attempts / ");
        Serial.print(_securityConfig.windowSeconds);
        Serial.print("s window / ");
        Serial.print(_securityConfig.blockMinutes);
        Serial.println("m block");
    }
    else
    {
        _wifiConnected = false;
        Serial.println("\n[WiFi] Could not connect. Using default security config.");

        // Disable auto-reconnect to avoid NO_AP_FOUND spam
        WiFi.setAutoReconnect(false);
        WiFi.disconnect(true);
        _lastWiFiRetry = millis();

        _bruteForceGuard.configure(_securityConfig.maxAttempts,
                                   static_cast<unsigned long>(_securityConfig.windowSeconds) * 1000,
                                   static_cast<unsigned long>(_securityConfig.blockMinutes) * 60000);
    }

    // ── Synchronise lock state with backend at boot ──
    // If the backend reports an active block (e.g. system was blocked
    // before a restart), start in BlockedState so the block survives
    // the reboot. Otherwise enter LockedState normally.
    if (_wifiConnected)
    {
        PinStatus lockSt = _api.fetchLockStatus();
        if (lockSt.blocked)
        {
            Serial.print("[PIN] Backend reports blocked. ");
            Serial.print(lockSt.remainingSeconds);
            Serial.println("s remaining. Entering BlockedState...");
            _ctx.blockedUntil = millis() + static_cast<unsigned long>(lockSt.remainingSeconds) * 1000;
            _pinDoor.transitionTo(_pinDoor.blockedState(), _ctx);
        }
        else
        {
            _pinDoor.current()->enter(_ctx);
        }
    }
    else
    {
        _pinDoor.current()->enter(_ctx);
    }

    // Initialize RFID door (starts in IdleState)
    _rfidDoor.current()->enter(_rfidCtx);

    Serial.println("[PIN] Enter your 4-digit PIN and press #");
    Serial.println("[RFID] Counter door ready. Tap card to enter.");
}

// ═════════════════════════════════════════════════════════════════════════════
//  loop()
// ═════════════════════════════════════════════════════════════════════════════

void SystemController::loop()
{
    // ── Non-blocking updates ──
    _ctx.leds.update();
    _rfidLeds.update();
    _ctx.sensor.update();
    _rfidSensor.update();
    // _irSensor.update();  // DISABLED — testing PIN + RFID first

    // ── IR motion detection ── DISABLED (testing PIN + RFID first)
    // To re-enable: uncomment _irSensor.begin(), _irSensor.update(), and this block.
    // See engram memory: integration/firmware-backend-analysis
    /*
    if (_irSensor.wasTriggered())
    {
        if (_sensor.isOpen() || _rfidSensor.isOpen())
        {
            // Door open: ignore IR triggers to avoid false positives
            _irSensor.clearTriggered();
        }
        else
        {
            // All doors closed: count pulses
            if (_irPulseCount == 0)
            {
                _irWindowStart = millis();
            }
            _irPulseCount++;

            if (_irPulseCount >= IR_ALARM_THRESHOLD)
            {
                Serial.println("[IR] ALARM triggered! 3+ pulses detected.");
                _ctx.api.postIrEvent(_irPulseCount, false, "ALARM");
                _ctx.alarm.trigger("IR");
                _irPulseCount = 0;
                _irWindowStart = 0;
            }

            _irSensor.clearTriggered();
        }
    }

    // Reset pulse counter if the 30-second window expired
    if (_irPulseCount > 0 && millis() - _irWindowStart >= IR_WINDOW_MS)
    {
        _irPulseCount = 0;
        _irWindowStart = 0;
    }
    */

    // ── WiFi retry ──
    // If disconnected, retry with progressive backoff (5s → 30s → 60s → 5min)
    if (!_wifiConnected && millis() - _lastWiFiRetry >= WIFI_BACKOFF_MS[_wifiBackoffStep])
    {
        _lastWiFiRetry = millis();
        _wifiBackoffStep = min(_wifiBackoffStep + 1, WIFI_BACKOFF_COUNT - 1);

        Serial.print("[WiFi] Retrying connection (backoff step ");
        Serial.print(_wifiBackoffStep);
        Serial.println(")...");
        WiFi.begin(WIFI_SSID, WIFI_PASS);
    }

    // Detect when WiFi just reconnected
    if (!_wifiConnected && WiFi.status() == WL_CONNECTED)
    {
        _wifiConnected = true;
        _wifiBackoffStep = 0;
        Serial.println("[WiFi] Reconnected!");
        Serial.print("[WiFi] IP: ");
        Serial.println(WiFi.localIP());

        _securityConfig = _api.fetchSecurityConfig();
        _ctx.postPinWindowMs = static_cast<unsigned long>(_securityConfig.postPinWindowSeconds) * 1000;
        _bruteForceGuard.configure(_securityConfig.maxAttempts,
                                   static_cast<unsigned long>(_securityConfig.windowSeconds) * 1000,
                                   static_cast<unsigned long>(_securityConfig.blockMinutes) * 60000);
    }

    // ── PIN polling ──
    std::string newPin = _ctx.api.pollPin();
    if (!newPin.empty())
    {
        _pinStorage.savePin(newPin);
        _ctx.pinEntry.setStoredPin(newPin);
        Serial.println("[PIN] PIN updated via polling: " + String(newPin.c_str()));
    }

    // ── Pending event flush ──
    _ctx.api.flushPendingEvents();

    // ── Alarm guard ──
    // If the alarm is active (triggered by PIN or RFID) and the PIN door
    // isn't already in AlarmState, transition it for visual/sound feedback.
    // Both doors: green/red LED shows door state, red LED blinks for alarm.
    if (_ctx.alarm.isActive() && _pinDoor.current() != _pinDoor.alarmState())
    {
        Serial.println("[ALARM] Transitioning to AlarmState.");
        _pinDoor.transitionTo(_pinDoor.alarmState(), _ctx);
        _leds.alarmBlinkOn();
        _rfidLeds.alarmBlinkOn();
    }

    // Stop alarm blink when alarm is deactivated (from any source:
    // PIN entry, RFID card, frontend dismiss, or polling timeout).
    // Must check BEFORE updating _alarmWasActive so the flag still
    // holds the previous tick's value.
    if (!_ctx.alarm.isActive() && _alarmWasActive)
    {
        _leds.alarmBlinkOff();
        _rfidLeds.alarmBlinkOff();
    }
    _alarmWasActive = _ctx.alarm.isActive();

    // If alarm was cleared externally (e.g. by RFID card) while PIN door
    // is still in AlarmState, transition back out to the appropriate state.
    if (!_ctx.alarm.isActive() && _pinDoor.current() == _pinDoor.alarmState())
    {
        Serial.println("[ALARM] Alarm cleared. Exiting AlarmState.");
        if (_ctx.bruteForce.isBlocked())
            _pinDoor.transitionTo(_pinDoor.blockedState(), _ctx);
        else if (_ctx.sensor.isOpen())
            _pinDoor.transitionTo(_pinDoor.unlockedState(), _ctx);
        else
            _pinDoor.transitionTo(_pinDoor.lockedState(), _ctx);
    }

    // Auto-clear alarm after 15 minutes if not manually stopped
    _ctx.alarm.checkTimeout();

    // ── Alarm sync with backend ──
    // Poll the backend every 3 seconds while the local alarm is active.
    // If the alarm was dismissed from the frontend UI, the backend will
    // report no active alarm, and we clear the local AlarmManager.
    //
    // EXCEPTION: brute-force alarms are NOT cleared here. They can only
    // be resolved by admin unblock (pin status polling below) or auto-timeout.
    // Otherwise a failed BLOCKED HTTP event would cause a false dismissal.
    if (_ctx.alarm.isActive() && !_ctx.bruteForce.isBlocked() && millis() - _lastAlarmSyncPoll >= ALARM_SYNC_POLL_MS)
    {
        _lastAlarmSyncPoll = millis();
        if (!_api.isBackendAlarmActive())
        {
            Serial.println("[ALARM] Alarm dismissed from frontend. Clearing locally.");
            _ctx.alarm.clear();
        }
    }

    // ── PIN status polling (unblock from frontend) ──
    // Poll GET /api/pin/status every 5s while blocked. If an admin
    // unblocks via the frontend, reset the local brute-force guard
    // and transition back to LockedState.
    if (_ctx.bruteForce.isBlocked() && millis() - _lastPinStatusPoll >= PIN_STATUS_POLL_MS)
    {
        _lastPinStatusPoll = millis();
        PinStatus st = _api.fetchPinStatus();
        if (!st.blocked)
        {
            Serial.println("[PIN] Unblocked from frontend. Resuming normal operation.");
            _ctx.bruteForce.reset();
            _ctx.blockedUntil = 0;
            _ctx.alarm.clear(); // admin unblock resolves alarm too
            if (_pinDoor.current() != _pinDoor.lockedState())
                _pinDoor.transitionTo(_pinDoor.lockedState(), _ctx);
        }
    }

    // ── Key reading + state processing ──
    _pinDoor.handle(_ctx);

    // ── RFID counter door ──
    _rfidDoor.handle(_rfidCtx);

    // ── Loop delay ──
    delay(DELAY_LOOP_MS);
}
