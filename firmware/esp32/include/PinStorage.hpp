#ifndef PIN_STORAGE_HPP
#define PIN_STORAGE_HPP

#include <Arduino.h>
#include <Preferences.h>
#include <string>

#include "interfaces/IPinStorage.hpp"

// PIN persistence in the ESP32's non-volatile storage (NVS).
//
// Saves the PIN in the "nvs" partition using the Arduino/ESP32
// Preferences API. This way the PIN survives microcontroller resets
// without depending on the backend (useful as a fallback).
//
// Namespace: "pin", key: "pin"
// If no PIN has ever been saved, loadPin() persists the defaultPin
// on first read.

class PinStorage : public IPinStorage
{
public:
    void begin();

    // Read the PIN from NVS. If it doesn't exist, save the defaultPin
    // and return it.
    std::string loadPin(const std::string& defaultPin) override;

    // Write the PIN to NVS.
    void savePin(const std::string& pin) override;

private:
    Preferences _prefs;
    static constexpr const char* NAMESPACE = "pin";
    static constexpr const char* KEY_PIN = "pin";
};

#endif // PIN_STORAGE_HPP
