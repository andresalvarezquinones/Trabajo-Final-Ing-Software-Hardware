#ifndef I_API_CLIENT_HPP
#define I_API_CLIENT_HPP

#include <string>

// ── PIN lockout status (polled while blocked) ───────────────────────────────
// The firmware polls this endpoint every few seconds while blocked
// to detect when an admin unblocks the device from the dashboard.

struct PinStatus
{
    bool blocked = false;
    int remainingSeconds = 0;
};

// Interface for backend communication.
//
// pollPin() asks if the PIN changed — returns the new PIN
// or empty string if unchanged.
// postAccessEvent() reports access attempts (success/failure).
// flushPendingEvents() retries events that couldn't be sent.
// fetchPinStatus() checks whether the PIN is currently blocked.
//
// The real ApiClient uses HTTPClient and WiFi. The mock
// returns whatever the test wants without touching the network.

class IApiClient
{
public:
    virtual std::string pollPin() = 0;
    virtual bool postAccessEvent(bool success, const char* cause, const char* method = "PIN") = 0;
    virtual void flushPendingEvents() = 0;
    virtual PinStatus fetchPinStatus() = 0;

    // Validates an RFID card UID against the backend.
    // Returns true if the card is authorised and active.
    // Returns false on any network or backend error (safe-fail).
    virtual bool validateRfid(const std::string& uid, const std::string& readerId = "counter-1") = 0;

    // Reports an infrared event (ALARM only — ALERT is not sent from firmware).
    // POST /api/sensor/ir-event. Returns true if the backend accepted the event (201).
    // Safe-fail: returns false on any network or backend error.
    virtual bool postIrEvent(int pulseCount, bool doorOpen, const char* alertType) = 0;

    // Dismisses the active alarm in the backend.
    // POST /api/alarms/dismiss-active. Called when PIN or RFID card clears
    // the alarm locally.
    virtual void dismissActiveAlarm() = 0;

    // Checks whether there is an active alarm in the backend.
    // GET /api/alarms/active. Used to synchronise the local AlarmManager
    // when the alarm is dismissed from the frontend.
    // Returns true if the backend has an active alarm, false otherwise.
    virtual bool isBackendAlarmActive() = 0;

    virtual ~IApiClient() = default;
};

#endif
