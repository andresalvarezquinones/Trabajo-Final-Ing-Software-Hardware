#ifndef PIN_ENTRY_HPP
#define PIN_ENTRY_HPP

#include <Arduino.h>
#include <string>

#include "interfaces/IPinEntry.hpp"

// Manages the PIN entry buffer in RAM and compares it against the
// stored PIN (which may come from PinStorage or the backend).
//
// Supports:
//   - Adding digits one by one (up to PIN_LENGTH)
//   - Deleting the last digit (* key or delete)
//   - Resetting the entire buffer
//   - Validating against the stored PIN
//
// The stored PIN is set with setStoredPin(). The buffer lives in
// RAM, not in NVS — it is for user input only.

class PinEntry : public IPinEntry
{
public:
    PinEntry(int pinLength); // typically 4

    void addDigit(char digit); // add a digit to the buffer
    void deleteLast();         // remove the last digit
    bool validate();           // compare buffer against _storedPin
    void reset();              // clear the entire buffer
    int enteredCount() const;  // how many digits entered so far

    void setStoredPin(const std::string& pin); // the PIN to validate against

private:
    static constexpr int MAX_PIN_LENGTH = 4;

    std::string _storedPin;
    int _pinLength;
    char _buffer[MAX_PIN_LENGTH + 1]; // +1 for null terminator
    int _digitCount;
};

#endif // PIN_ENTRY_HPP
