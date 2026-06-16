#include "PinEntry.hpp"

PinEntry::PinEntry(int pinLength)
    : _pinLength(pinLength)
    , _digitCount(0)
{
    reset();
}

// ── addDigit() ──────────────────────────────────────────────────────────────
// Adds a digit to the buffer. If already full (e.g. 4 of 4 digits),
// ignores the call. The academic PIN is 4 digits, but this class
// supports any length passed in the constructor.
//
// Note: no validation that the char is '0'-'9' — the caller is
// expected to filter (the keypad only passes digits, *, and #).

void PinEntry::addDigit(char digit)
{
    if (_digitCount < _pinLength)
        _buffer[_digitCount++] = digit;
}

// ── deleteLast() ────────────────────────────────────────────────────────────
// Removes the last entered digit. If the buffer is empty, does nothing.
// Typically called from the '*' key which acts as "delete".

void PinEntry::deleteLast()
{
    if (_digitCount > 0)
        _buffer[--_digitCount] = 0;
}

// ── validate() ──────────────────────────────────────────────────────────────
// Compares the entire buffer against the stored PIN _storedPin.
// Returns true only if:
//   1. The entered digit count matches PIN_LENGTH
//   2. There is a stored PIN (not empty)
//   3. They match exactly
//
// The buffer is converted to a String for comparison. Not efficient,
// but with 4 digits it does not matter at all.

bool PinEntry::validate()
{
    if (_digitCount != _pinLength)
        return false;
    if (_storedPin.empty())
        return false;

    std::string enteredPin;
    enteredPin.reserve(_pinLength);
    for (int i = 0; i < _pinLength; i++) enteredPin += _buffer[i];

    return enteredPin == _storedPin;
}

// ── reset() ─────────────────────────────────────────────────────────────────
// Empties the buffer: sets _digitCount to 0 and fills it with '\0'.
// After a successful or failed validation, main.cpp calls reset()
// to prepare for the next entry.

void PinEntry::reset()
{
    _digitCount = 0;
    for (int i = 0; i < MAX_PIN_LENGTH + 1; i++) _buffer[i] = 0;
}

// ── Helper methods ───────────────────────────────────────────────────────────

int PinEntry::enteredCount() const
{
    return _digitCount;
}
void PinEntry::setStoredPin(const std::string& pin)
{
    _storedPin = pin;
}
