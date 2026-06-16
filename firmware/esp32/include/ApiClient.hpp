#ifndef API_CLIENT_HPP
#define API_CLIENT_HPP

#include "interfaces/IApiClient.hpp"
#include <Arduino.h>
#include <ArduinoJson.h>
#include <HTTPClient.h>
#include <cstring>
#include <string>

// ── Pending event (retry queue) ─────────────────────────────────────────────
// If postAccessEvent() or postIrEvent() fails (no WiFi, backend down), the
// event is stored in a circular buffer inside ApiClient and replayed later
// by flushPendingEvents().
//
// Two event types share the same queue via a union:
//   - ACCESS : PIN/RFID access attempts
//   - IR     : infrared motion events (alarm)

enum class EventType
{
    ACCESS,
    IR
};

struct AccessEvent
{
    bool success;
    char cause[24]; // "INVALID_PIN", "BLOCKED", "TIMEOUT", "SYSTEM_ERROR"
    char method[8]; // "PIN" or "RFID"
};

struct IrEvent
{
    int pulseCount;
    bool doorOpen;
    char alertType[8]; // "ALARM"
};

union EventPayload
{
    AccessEvent access;
    IrEvent ir;
};

struct PendingEvent
{
    EventType type;
    EventPayload payload;
};

// ── Security configuration (fetched from backend at boot) ───────────────────
// These parameters control brute force protection and PIN timing.
// If the backend is unreachable, the firmware falls back to these defaults.

struct SecurityConfig
{
    int maxAttempts = 5;
    int windowSeconds = 45;
    int blockMinutes = 15;
    int postPinWindowSeconds = 30;
};

// ── PIN lockout status (polled while blocked) ───────────────────────────────
// The firmware polls this endpoint every few seconds while blocked
// to detect when an admin unblocks the device from the dashboard.

// struct PinStatus
//{
//   bool blocked = false;
// int remainingSeconds = 0;
// };

// HTTP client for communicating with the backend.
//
// Three main operations:
//
//   1. pollPin() — NON-BLOCKING (mostly). Does a GET /api/pin/current
//      and returns the PIN in plain text if it changed since last time.
//      Uses progressive backoff (5s → 30s → 60s → 5min) when the
//      backend is unreachable.
//
//   2. postAccessEvent() — BLOCKING (~2s max). Reports an access
//      attempt to the backend via POST /api/access-events. If the
//      backend is unreachable, the event is queued for later retry.
//
//   3. flushPendingEvents() — call from loop(). Drains the retry queue
//      when WiFi is available.

class ApiClient : public IApiClient
{
public:
    // Base poll interval between successful attempts (10s)
    static constexpr unsigned long POLL_INTERVAL_MS = 10000;

    // Maximum pending events in the circular retry queue
    static constexpr int MAX_PENDING = 50;

    ApiClient(const char* host, int port);

    // NON-BLOCKING: returns the PIN if the backend responded with a new
    // one, or "" otherwise. Progressive backoff: 5s → 30s → 60s → 5min.
    std::string pollPin() override;

    // Reports an access event. If the backend doesn't respond, times out
    // after 2s and enqueues the event for later retry.
    // Blocking, but only called when the user presses #
    // (at least several seconds apart).
    bool postAccessEvent(bool success, const char* cause = nullptr, const char* method = "PIN") override;

    // Retry sending pending events (non-blocking).
    // Call from loop() after pollPin(). If WiFi is down, returns immediately.
    void flushPendingEvents() override;

    // Fetches the security configuration from the backend.
    // Called once at boot. Returns the config struct with its
    // default values when the backend is unreachable.
    SecurityConfig fetchSecurityConfig();

    // Checks whether the PIN is currently blocked.
    // Polled every few seconds while the firmware is in the
    // blocked state. Returns the lockout status.
    PinStatus fetchPinStatus();

    // Validates an RFID card UID against the backend.
    // POST /api/rfid/validate. Returns true if the card is
    // authorised and active. Safe-fail: returns false on any error.
    bool validateRfid(const std::string& uid, const std::string& readerId = "counter-1") override;

    // Checks the backend lock status at boot.
    // GET /api/system/lock-status. Returns whether the system
    // is currently locked from the backend's perspective.
    // Used primarily for initial state sync on startup.
    PinStatus fetchLockStatus();

    // Reports an infrared event (ALARM only — ALERT is not sent from firmware).
    // POST /api/sensor/ir-event. Returns true if the backend accepted the event (201).
    // Safe-fail: returns false on any network or backend error.
    bool postIrEvent(int pulseCount, bool doorOpen, const char* alertType) override;

    // Dismisses the active alarm in the backend.
    // POST /api/alarms/dismiss-active. Called when PIN or RFID card clears
    // the alarm locally, so the backend alarm stays in sync.
    void dismissActiveAlarm();

    // Checks whether there is an active alarm in the backend.
    // GET /api/alarms/active. Returns true if the backend has an active
    // alarm. Used to synchronise the local AlarmManager when the alarm
    // is dismissed from the frontend.
    bool isBackendAlarmActive() override;

private:
    // Progressive backoff in milliseconds
    enum Backoff : unsigned long
    {
        STEP_1 = 5000,   // 1st retry: 5 seconds
        STEP_2 = 30000,  // 2nd retry: 30 seconds
        STEP_3 = 60000,  // 3rd retry: 1 minute
        STEP_4 = 300000, // 4th+ retry: 5 minutes (cap)
    };

    static constexpr unsigned long BACKOFF_STEPS[] = {STEP_1, STEP_2, STEP_3, STEP_4};
    static constexpr int BACKOFF_COUNT = 4;

    const char* _host;
    int _port;

    unsigned long _lastPollAt = 0;
    String _lastKnownPin = "";
    int _backoffStep = 0;
    unsigned long _nextPollAllowedAt = 0;

    // ── Retry queue ──
    PendingEvent _pending[MAX_PENDING];
    int _pendingHead = 0;  // next slot to write (push here)
    int _pendingTail = 0;  // next slot to read (pop from here)
    int _pendingCount = 0; // how many events are queued

    // Push an access event to the circular buffer (discards oldest if full)
    void _enqueueAccessEvent(bool success, const char* cause, const char* method);

    // Push an IR event to the circular buffer (discards oldest if full)
    void _enqueueIrEvent(int pulseCount, bool doorOpen, const char* alertType);

    // Pop the oldest event; returns false if queue is empty
    bool _dequeuePending(PendingEvent& ev);

    String _buildUrl(const char* path) const;
    String _fetchCurrentPin();
};

#endif // API_CLIENT_HPP
