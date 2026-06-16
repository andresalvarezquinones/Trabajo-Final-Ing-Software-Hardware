#include "Rc522RfidReader.hpp"

#include <Arduino.h>
#include <cstring>

// ── Default SPI pins for ESP32-S3 N16R8 ─────────────────────────────────────
// All on the right-side header, avoiding:
//   keypad      → 4-7, 15-17  (left header)
//   magnetic    → 10          (right header)
//   LED portón  → 9           (right header)
//   native USB  → 19, 20      (left header)
//   UART        → 43, 44      (right header)
#ifndef RFID_SCK_PIN
#define RFID_SCK_PIN 12 // SPI Clock
#endif
#ifndef RFID_MOSI_PIN
#define RFID_MOSI_PIN 11 // Master Out Slave In
#endif
#ifndef RFID_MISO_PIN
#define RFID_MISO_PIN 13 // Master In Slave Out
#endif
#ifndef RFID_CS_PIN
#define RFID_CS_PIN 14 // SDA (SS)
#endif
#ifndef RFID_RST_PIN
#define RFID_RST_PIN 2 // RST
#endif

// ── Default debounce window ─────────────────────────────────────────────────
#ifndef RFID_DEBOUNCE_MS
#define RFID_DEBOUNCE_MS 500
#endif

// ═════════════════════════════════════════════════════════════════════════════
//  Constructor
// ═════════════════════════════════════════════════════════════════════════════

Rc522RfidReader::Rc522RfidReader()
    : _mfrc(RFID_CS_PIN, RFID_RST_PIN)
    , _debounceMs(RFID_DEBOUNCE_MS)
    , _lastReadAt(0)
{
    // Initialise the default key (0xFF, 0xFF, …)
    for (byte& b : _key.keyByte)
    {
        b = 0xFF;
    }
}

// ═════════════════════════════════════════════════════════════════════════════
//  begin
// ═════════════════════════════════════════════════════════════════════════════

void Rc522RfidReader::begin()
{
    SPI.begin(RFID_SCK_PIN, RFID_MISO_PIN, RFID_MOSI_PIN, RFID_CS_PIN);
    _mfrc.PCD_Init();
    _mfrc.PCD_DumpVersionToSerial(); // Print version info for debugging

    Serial.print("[RFID] RC522 initialised — SCK=");
    Serial.print(RFID_SCK_PIN);
    Serial.print(" MOSI=");
    Serial.print(RFID_MOSI_PIN);
    Serial.print(" MISO=");
    Serial.print(RFID_MISO_PIN);
    Serial.print(" CS=");
    Serial.print(RFID_CS_PIN);
    Serial.print(" RST=");
    Serial.println(RFID_RST_PIN);
}

// ═════════════════════════════════════════════════════════════════════════════
//  isCardPresent
// ═════════════════════════════════════════════════════════════════════════════

bool Rc522RfidReader::isCardPresent()
{
    return _mfrc.PICC_IsNewCardPresent();
}

// ═════════════════════════════════════════════════════════════════════════════
//  readUid
// ═════════════════════════════════════════════════════════════════════════════

std::string Rc522RfidReader::readUid()
{
    if (!_mfrc.PICC_ReadCardSerial())
    {
        return ""; // read failed
    }

    std::string uid = _uidToString(_mfrc.uid);

    // Halt the card so it can be re-detected on the next cycle.
    _mfrc.PICC_HaltA();

    // ── Debounce ────────────────────────────────────────────────────────
    unsigned long now = millis();
    if (uid == _lastUid && (now - _lastReadAt) < _debounceMs)
    {
        return ""; // same UID read too soon — discard
    }

    _lastUid = uid;
    _lastReadAt = now;
    return uid;
}

// ═════════════════════════════════════════════════════════════════════════════
//  setDebounceMs
// ═════════════════════════════════════════════════════════════════════════════

void Rc522RfidReader::setDebounceMs(unsigned long ms)
{
    _debounceMs = ms;
}

// ═════════════════════════════════════════════════════════════════════════════
//  _uidToString (static)
// ═════════════════════════════════════════════════════════════════════════════

std::string Rc522RfidReader::_uidToString(const MFRC522::Uid& uid)
{
    std::string result;
    result.reserve(static_cast<size_t>(uid.size) * 2);

    for (byte i = 0; i < uid.size; ++i)
    {
        char nibble[3];
        snprintf(nibble, sizeof(nibble), "%02X", uid.uidByte[i]);
        result += nibble;
    }

    return result;
}
