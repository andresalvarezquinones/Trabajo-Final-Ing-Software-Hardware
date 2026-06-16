#include "PinStorage.hpp"

// ── begin() ─────────────────────────────────────────────────────────────────
// Opens the "pin" namespace in NVS (non-volatile storage). The 'false'
// flag means read-write mode (not read-only).
//
// Must be called once at program startup, before using loadPin()
// or savePin().

void PinStorage::begin()
{
    _prefs.begin(NAMESPACE, false);
}

// ── loadPin() ───────────────────────────────────────────────────────────────
// Returns the PIN saved in NVS, or the defaultPin if none was saved yet.
// In that case, it also persists it automatically so the next read
// finds it.
//
// This avoids asking the backend on every boot; the PIN is updated
// when the backend notifies a new one (via pollPin() in main.cpp).

std::string PinStorage::loadPin(const std::string& defaultPin)
{
    String arduinoDefault(defaultPin.c_str());

    if (!_prefs.isKey(KEY_PIN))
    {
        savePin(defaultPin);
        return defaultPin;
    }

    String stored = _prefs.getString(KEY_PIN, "");
    return std::string(stored.c_str());
}

// ── savePin() ───────────────────────────────────────────────────────────────
// Persists the PIN in NVS. Called when main.cpp receives a new PIN
// from the backend. The PIN survives ESP32 resets or WiFi disconnection.

void PinStorage::savePin(const std::string& pin)
{
    _prefs.putString(KEY_PIN, String(pin.c_str()));
}
