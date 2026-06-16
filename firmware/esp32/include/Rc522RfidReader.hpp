#ifndef RC522_RFID_READER_HPP
#define RC522_RFID_READER_HPP

#include "interfaces/IRfidReader.hpp"
#include <MFRC522.h>

/// MFRC522-based RFID reader implementation.
/// All pins are on the right-side header (avoiding 4-7, 9-10, 19-20).

class Rc522RfidReader : public IRfidReader
{
public:
    Rc522RfidReader();

    void begin() override;
    bool isCardPresent() override;
    std::string readUid() override;
    void setDebounceMs(unsigned long ms) override;

private:
    MFRC522 _mfrc;            // CS=GPIO14, RST=GPIO2
    MFRC522::MIFARE_Key _key; // Default key (0xFF…)
    unsigned long _debounceMs;
    unsigned long _lastReadAt;
    std::string _lastUid;

    static std::string _uidToString(const MFRC522::Uid& uid);
};

#endif
