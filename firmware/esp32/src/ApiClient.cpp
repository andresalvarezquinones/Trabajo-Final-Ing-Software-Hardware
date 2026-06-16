#include "ApiClient.hpp"

// Required by the ESP32 linker to resolve the address of the BACKOFF_STEPS
// array declared in the header. Without this: "undefined reference".
constexpr unsigned long ApiClient::BACKOFF_STEPS[];

ApiClient::ApiClient(const char* host, int port)
    : _host(host)
    , _port(port)
{
}

// ── _buildUrl() ──────────────────────────────────────────────────────────────
// Builds the full URL: http://192.168.1.100:3000/api/pin/current

String ApiClient::_buildUrl(const char* path) const
{
    String url = "http://";
    url += _host;
    url += ":";
    url += _port;
    url += path;
    return url;
}

// ── _fetchCurrentPin() ──────────────────────────────────────────────────────
// Does GET /api/pin/current and extracts the "pin" field from the JSON response.
//
// The backend returns something like:
//   { "pin": "1234" }
//
// WiFiClient timeout is lowered to 2000ms because the default is 5000ms
// and we don't want the system to hang for 5 seconds if the backend
// doesn't respond. 2000ms is enough for a local network.
//
// Returns the PIN as a String, or an empty string on failure.

String ApiClient::_fetchCurrentPin()
{
    // No WiFi, no point trying
    if (WiFi.status() != WL_CONNECTED)
        return "";

    // Create our own WiFiClient so we can set a custom timeout
    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/pin/current"));
    http.setTimeout(2000);

    // GET /api/pin/current
    int statusCode = http.GET();

    // Only 200 OK matters
    if (statusCode != 200)
    {
        http.end();
        return "";
    }

    // Read the body and close the connection
    String body = http.getString();
    http.end();

    // Parse JSON: expects { "data": { "pin": "1234" }, "error": null, "pagination": null }
    JsonDocument doc;
    DeserializationError error = deserializeJson(doc, body);
    if (error)
        return "";

    const char* pin = doc["data"]["pin"];
    return pin ? String(pin) : "";
}

// ── pollPin() ───────────────────────────────────────────────────────────────
// NON-BLOCKING (mostly). Called from the main loop() on EVERY iteration.
// Does three quick checks and returns immediately:
//
//   1. Backoff: if we're waiting to retry, returns "" right away.
//      The wait can be 5s, 30s, 60s or 5min.
//
//   2. Base interval: has at least 10s passed since the last successful poll?
//      If not, returns "".
//
//   3. HTTP: if both checks pass, does GET /api/pin/current.
//        - On failure → schedules backoff, returns ""
//        - On success but PIN unchanged → returns ""
//        - On success with new PIN → saves it and returns it

std::string ApiClient::pollPin()
{
    // ── 1. Backoff: are we in a wait period? ──
    // Can't poll until _nextPollAllowedAt has elapsed.
    // Set when the connection fails (see below).
    if (millis() < _nextPollAllowedAt)
        return "";

    // ── 2. Base polling interval (10s) ──
    // _lastPollAt is updated ONLY when we actually attempt HTTP,
    // not when we bail out due to backoff or interval.
    if (millis() - _lastPollAt < POLL_INTERVAL_MS)
        return "";

    // Mark that we're attempting (even if it fails later)
    _lastPollAt = millis();

    // ── 3. Try to fetch the PIN from the backend ──
    String newPin = _fetchCurrentPin();

    if (newPin.length() == 0)
    {
        // ── FAILURE: backend didn't respond (timeout, down, etc.) ──
        // Increase backoff step: 0→1→2→3 (5s→30s→60s→5min).
        // Once at step 3, stay there until it responds.
        _backoffStep = min(_backoffStep + 1, BACKOFF_COUNT - 1);
        _nextPollAllowedAt = millis() + BACKOFF_STEPS[_backoffStep];

        Serial.print("[HTTP] Backoff: retry in ");
        Serial.print(BACKOFF_STEPS[_backoffStep] / 1000);
        Serial.println("s");
        return "";
    }

    // ── 4. SUCCESS: backend responded ──
    // Reset backoff to zero (next retry in 10s).
    _backoffStep = 0;
    _nextPollAllowedAt = 0;

    // Same PIN as before? Nothing to do.
    if (newPin == _lastKnownPin)
        return "";

    // New or changed PIN: save and return it
    _lastKnownPin = newPin;
    return newPin.c_str();
}

// ── _enqueueAccessEvent() ───────────────────────────────────────────────────
// Pushes an access event to the circular retry queue. If the queue is full,
// the oldest event is discarded to make room (ring-buffer eviction).

void ApiClient::_enqueueAccessEvent(bool success, const char* cause, const char* method)
{
    // ── Full? discard oldest (move tail forward) ──
    if (_pendingCount >= MAX_PENDING)
    {
        _pendingTail = (_pendingTail + 1) % MAX_PENDING;
        _pendingCount--;
    }

    // ── Write at head ──
    _pending[_pendingHead].type = EventType::ACCESS;
    _pending[_pendingHead].payload.access.success = success;

    if (cause != nullptr)
        strncpy(_pending[_pendingHead].payload.access.cause,
                cause,
                sizeof(_pending[_pendingHead].payload.access.cause) - 1);
    else
        _pending[_pendingHead].payload.access.cause[0] = '\0';

    _pending[_pendingHead].payload.access.cause[sizeof(_pending[_pendingHead].payload.access.cause) - 1] = '\0';

    if (method != nullptr)
        strncpy(_pending[_pendingHead].payload.access.method,
                method,
                sizeof(_pending[_pendingHead].payload.access.method) - 1);
    else
        strncpy(_pending[_pendingHead].payload.access.method,
                "PIN",
                sizeof(_pending[_pendingHead].payload.access.method) - 1);

    _pending[_pendingHead].payload.access.method[sizeof(_pending[_pendingHead].payload.access.method) - 1] = '\0';

    _pendingHead = (_pendingHead + 1) % MAX_PENDING;
    _pendingCount++;

    Serial.print("[HTTP] Enqueued access event. Pending: ");
    Serial.println(_pendingCount);
}

// ── _enqueueIrEvent() ────────────────────────────────────────────────────
// Pushes an infrared event to the circular retry queue. If the queue is full,
// the oldest event is discarded to make room (ring-buffer eviction).

void ApiClient::_enqueueIrEvent(int pulseCount, bool doorOpen, const char* alertType)
{
    // ── Full? discard oldest (move tail forward) ──
    if (_pendingCount >= MAX_PENDING)
    {
        _pendingTail = (_pendingTail + 1) % MAX_PENDING;
        _pendingCount--;
    }

    // ── Write at head ──
    _pending[_pendingHead].type = EventType::IR;
    _pending[_pendingHead].payload.ir.pulseCount = pulseCount;
    _pending[_pendingHead].payload.ir.doorOpen = doorOpen;

    if (alertType != nullptr)
        strncpy(_pending[_pendingHead].payload.ir.alertType,
                alertType,
                sizeof(_pending[_pendingHead].payload.ir.alertType) - 1);
    else
        strncpy(_pending[_pendingHead].payload.ir.alertType,
                "ALARM",
                sizeof(_pending[_pendingHead].payload.ir.alertType) - 1);

    _pending[_pendingHead].payload.ir.alertType[sizeof(_pending[_pendingHead].payload.ir.alertType) - 1] = '\0';

    _pendingHead = (_pendingHead + 1) % MAX_PENDING;
    _pendingCount++;

    Serial.print("[HTTP] Enqueued IR event. Pending: ");
    Serial.println(_pendingCount);
}

// ── _dequeuePending() ────────────────────────────────────────────────────────
// Pops the oldest event from the retry queue. Returns false if empty.

bool ApiClient::_dequeuePending(PendingEvent& ev)
{
    if (_pendingCount <= 0)
        return false;

    ev = _pending[_pendingTail];
    _pendingTail = (_pendingTail + 1) % MAX_PENDING;
    _pendingCount--;

    return true;
}

// ── postAccessEvent() ───────────────────────────────────────────────────────
// Enqueues an access event for async delivery.
// NON-BLOCKING — always returns immediately.
//
// Payload:
//   { "method": "PIN",  "success": true }
//   { "method": "PIN",  "success": false, "cause": "INVALID_PIN" }
//   { "method": "RFID", "success": true }
//   { "method": "RFID", "success": false, "cause": "INVALID_CARD" }
//
// The actual HTTP POST is handled by flushPendingEvents() on the next
// loop() iteration with a 2-second timeout.

bool ApiClient::postAccessEvent(bool success, const char* cause, const char* method)
{
    _enqueueAccessEvent(success, cause, method);
    return false;
}

// ── flushPendingEvents() ─────────────────────────────────────────────────────
// NON-BLOCKING. Called from loop() after pollPin(). Drains the retry
// queue by attempting to send each pending event. If WiFi is down or
// the backend is unreachable, the remaining events stay queued and
// will be retried on the next loop iteration.

void ApiClient::flushPendingEvents()
{
    // Nothing to send
    if (_pendingCount == 0)
        return;

    // No WiFi: skip until the next loop
    if (WiFi.status() != WL_CONNECTED)
        return;

    // Backend is unreachable — use pollPin's backoff to avoid
    // redundant HTTP attempts. If poll is still waiting, skip.
    if (millis() < _nextPollAllowedAt)
        return;

    Serial.print("[HTTP] Flushing ");
    Serial.print(_pendingCount);
    Serial.println(" pending event(s)...");

    // Try to send every pending event. If one fails, stop and keep
    // the rest queued for the next flush.
    int attempts = _pendingCount;
    while (attempts > 0)
    {
        PendingEvent ev;
        if (!_dequeuePending(ev))
            break;

        String body;
        const char* endpoint;
        int expectedStatus;

        if (ev.type == EventType::ACCESS)
        {
            // ── ACCESS event ──
            // POST /api/access-events
            // Payload: { "method": "PIN", "success": true/false, "cause": "..." }
            JsonDocument doc;
            doc["method"] = ev.payload.access.method;
            doc["success"] = ev.payload.access.success;
            if (!ev.payload.access.success && ev.payload.access.cause[0] != '\0')
                doc["cause"] = ev.payload.access.cause;

            serializeJson(doc, body);
            endpoint = "/api/access-events";
            expectedStatus = 201;
        }
        else
        {
            // ── IR event ──
            // POST /api/sensor/ir-event
            // Payload: { "sensorId": "ir_gate", "pulseCount": 3, "doorOpen": false, "alertType": "ALARM" }
            JsonDocument doc;
            doc["sensorId"] = "ir_gate";
            doc["pulseCount"] = ev.payload.ir.pulseCount;
            doc["doorOpen"] = ev.payload.ir.doorOpen;
            doc["alertType"] = ev.payload.ir.alertType;

            serializeJson(doc, body);
            endpoint = "/api/sensor/ir-event";
            expectedStatus = 201;
        }

        WiFiClient client;
        client.setTimeout(2000);

        HTTPClient http;
        http.begin(client, _buildUrl(endpoint));
        http.addHeader("Content-Type", "application/json");
        http.setTimeout(2000);

        int statusCode = http.POST(body);
        http.end();

        if (statusCode == expectedStatus)
        {
            Serial.print("[HTTP] Flushed OK. Remaining: ");
            Serial.println(_pendingCount);
        }
        else
        {
            // Still failing: share the progressive backoff with pollPin
            // so both GET and POST throttle up together (5s→30s→60s→5min).
            _backoffStep = min(_backoffStep + 1, BACKOFF_COUNT - 1);
            _nextPollAllowedAt = millis() + BACKOFF_STEPS[_backoffStep];

            // Re-enqueue using the correct type-specific method
            if (ev.type == EventType::ACCESS)
            {
                _enqueueAccessEvent(ev.payload.access.success, ev.payload.access.cause, ev.payload.access.method);
            }
            else
            {
                _enqueueIrEvent(ev.payload.ir.pulseCount, ev.payload.ir.doorOpen, ev.payload.ir.alertType);
            }

            Serial.print("[HTTP] Flush failed. Remaining: ");
            Serial.println(_pendingCount);
            break;
        }

        attempts--;
    }
}

// ── fetchSecurityConfig() ─────────────────────────────────────────────────────
// Does GET /api/security/config and returns the security parameters.
//
// Called once at boot. If the backend is unreachable, the returned
// struct keeps its default values (5 attempts, 45s window, 15min
// block, 30s post-PIN window).
//
// The backend response uses the standard envelope:
//   { "data": { "maxAttempts": 5, "windowSeconds": 45, ... } }

SecurityConfig ApiClient::fetchSecurityConfig()
{
    SecurityConfig cfg;

    if (WiFi.status() != WL_CONNECTED)
        return cfg;

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/security/config"));
    http.setTimeout(2000);

    int statusCode = http.GET();
    if (statusCode != 200)
    {
        http.end();
        return cfg;
    }

    String body = http.getString();
    http.end();

    JsonDocument doc;
    DeserializationError error = deserializeJson(doc, body);
    if (error)
        return cfg;

    // Envelope: { "data": { ... } }
    JsonObject data = doc["data"];
    if (data.isNull())
        return cfg;

    cfg.maxAttempts = data["maxAttempts"] | cfg.maxAttempts;
    cfg.windowSeconds = data["windowSeconds"] | cfg.windowSeconds;
    cfg.blockMinutes = data["blockMinutes"] | cfg.blockMinutes;
    cfg.postPinWindowSeconds = data["postPinWindowSeconds"] | cfg.postPinWindowSeconds;

    Serial.print("[HTTP] Security config: ");
    Serial.print(cfg.maxAttempts);
    Serial.print(" attempts / ");
    Serial.print(cfg.windowSeconds);
    Serial.print("s window / ");
    Serial.print(cfg.blockMinutes);
    Serial.print("m block / ");
    Serial.print(cfg.postPinWindowSeconds);
    Serial.println("s post-PIN");

    return cfg;
}

// ── fetchPinStatus() ─────────────────────────────────────────────────────────
// Does GET /api/pin/status and returns whether the PIN is blocked.
//
// Polled every few seconds while the firmware is in the blocked
// state. The backend returns the lockout status and how many
// seconds are left:
//   { "data": { "blocked": true, "remainingSeconds": 842 } }
//
// When the backend is unreachable, the firmware assumes it is
// still blocked and tries again on the next poll cycle.

PinStatus ApiClient::fetchPinStatus()
{
    PinStatus st;

    if (WiFi.status() != WL_CONNECTED)
    {
        st.blocked = true;
        return st;
    }

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/pin/status"));
    http.setTimeout(2000);

    int statusCode = http.GET();
    if (statusCode != 200)
    {
        http.end();
        st.blocked = true;
        return st;
    }

    String body = http.getString();
    http.end();

    JsonDocument doc;
    DeserializationError error = deserializeJson(doc, body);
    if (error)
    {
        st.blocked = true;
        return st;
    }

    JsonObject data = doc["data"];
    if (data.isNull())
    {
        st.blocked = true;
        return st;
    }

    st.blocked = data["blocked"] | true;
    st.remainingSeconds = data["remainingSeconds"] | 0;

    return st;
}

// ── fetchLockStatus() ────────────────────────────────────────────────────────
// Does GET /api/system/lock-status and returns the system lock state.
//
// Called at boot to determine whether the system was left in a locked
// state from a previous session. The backend response uses the
// standard envelope:
//   { "data": { "locked": bool, "blockedAt": string|null, "windowOpenUntil": string|null } }
//
// When the backend is unreachable, we assume the system is NOT locked
// (safe default: let the local BruteForceGuard handle enforcement).

PinStatus ApiClient::fetchLockStatus()
{
    PinStatus st;

    if (WiFi.status() != WL_CONNECTED)
    {
        st.blocked = false;
        return st;
    }

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/system/lock-status"));
    http.setTimeout(2000);

    int statusCode = http.GET();
    if (statusCode != 200)
    {
        http.end();
        st.blocked = false;
        return st;
    }

    String body = http.getString();
    http.end();

    JsonDocument doc;
    DeserializationError error = deserializeJson(doc, body);
    if (error)
    {
        st.blocked = false;
        return st;
    }

    JsonObject data = doc["data"];
    if (data.isNull())
    {
        st.blocked = false;
        return st;
    }

    st.blocked = data["blocked"] | false;
    // remainingSeconds is best-effort from blockedAt
    st.remainingSeconds = data["remainingSeconds"] | 0;

    return st;
}

// ── validateRfid() ──────────────────────────────────────────────────────────
// POST /api/rfid/validate
//
// Request:  { "uid": "A1B2C3D4", "readerId": "counter-1" }
// Response: { "data": { "authorized": true, "cardAlias": "Juan" } }
//
// Returns true if the card is authorised and active.
// Returns false on any network or backend error (safe-fail).

bool ApiClient::validateRfid(const std::string& uid, const std::string& readerId)
{
    if (WiFi.status() != WL_CONNECTED)
        return false;

    // Build JSON payload
    JsonDocument reqDoc;
    reqDoc["uid"] = uid.c_str();
    reqDoc["readerId"] = readerId.c_str();

    String body;
    serializeJson(reqDoc, body);

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/rfid/validate"));
    http.addHeader("Content-Type", "application/json");
    http.setTimeout(2000);

    int statusCode = http.POST(body);
    if (statusCode != 200)
    {
        http.end();
        return false;
    }

    String responseBody = http.getString();
    http.end();

    JsonDocument respDoc;
    DeserializationError error = deserializeJson(respDoc, responseBody);
    if (error)
        return false;

    // Envelope: { "data": { "authorized": bool, "cardAlias": string|null } }
    JsonObject data = respDoc["data"];
    if (data.isNull())
        return false;

    bool authorised = data["authorized"] | false;

    Serial.print("[RFID] Backend validation: ");
    Serial.println(authorised ? "AUTHORISED" : "DENIED");

    return authorised;
}

// ── postIrEvent() ─────────────────────────────────────────────────────────────
// Enqueues an infrared event for async delivery.
// NON-BLOCKING — always returns immediately.
//
// The event is queued into the same retry buffer as access events.
// If WiFi is down, it will be re-sent by flushPendingEvents() later.
//
// NOTE: The firmware only sends ALARM events (not ALERT).
// ALERT is deprecated and will be removed from the backend.

bool ApiClient::postIrEvent(int pulseCount, bool doorOpen, const char* alertType)
{
    _enqueueIrEvent(pulseCount, doorOpen, alertType);
    return false;
}

// ── dismissActiveAlarm() ─────────────────────────────────────────────────────
// POST /api/alarms/dismiss-active — tells the backend the alarm was cleared.
// Best-effort: if the backend is unreachable, the alarm will eventually be
// dismissed manually from the frontend.

void ApiClient::dismissActiveAlarm()
{
    if (WiFi.status() != WL_CONNECTED)
        return;

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/alarms/dismiss-active"));
    http.setTimeout(2000);

    int statusCode = http.POST("");
    http.end();

    if (statusCode == 200)
        Serial.println("[HTTP] Alarm dismissed in backend.");
    else
        Serial.println("[HTTP] Could not dismiss alarm in backend.");
}

// ── isBackendAlarmActive() ────────────────────────────────────────────────────
// GET /api/alarms/active — checks whether the backend has an active alarm.
// Used by the firmware to synchronise its local AlarmManager when the alarm
// is dismissed from the frontend.
//
// Response envelope:
//   { "data": { "active": true } }
//
// Safe-fail: returns false on any network or backend error (no false positives).

bool ApiClient::isBackendAlarmActive()
{
    if (WiFi.status() != WL_CONNECTED)
        return false;

    WiFiClient client;
    client.setTimeout(2000);

    HTTPClient http;
    http.begin(client, _buildUrl("/api/alarms/active"));
    http.setTimeout(2000);

    int statusCode = http.GET();
    if (statusCode != 200)
    {
        http.end();
        return false;
    }

    String body = http.getString();
    http.end();

    JsonDocument doc;
    DeserializationError error = deserializeJson(doc, body);
    if (error)
        return false;

    JsonObject data = doc["data"];
    if (data.isNull())
        return false;

    return data["active"] | false;
}
