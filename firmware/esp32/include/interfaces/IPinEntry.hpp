#ifndef I_PIN_ENTRY_HPP
#define I_PIN_ENTRY_HPP

#include <string>

// Interface for the PIN entry buffer.
//
// addDigit() accumulates digits (max PIN_LENGTH).
// deleteLast() deletes the last digit (*).
// validate() compares the buffer against the stored PIN.
// reset() clears the buffer for the next attempt.
// setStoredPin() updates which PIN we validate against.
//
// Uses std::string instead of Arduino String so tests
// compile on the native PC. A 4-character PIN fits in
// SSO (Small String Optimization) — always on stack,
// zero heap fragmentation.
//
// See: guia-refactor-state-pattern.md section 2

class IPinEntry
{
public:
    virtual void addDigit(char digit) = 0;
    virtual void deleteLast() = 0;
    virtual bool validate() = 0;
    virtual void reset() = 0;
    virtual int enteredCount() const = 0;
    virtual void setStoredPin(const std::string& pin) = 0;
    virtual ~IPinEntry() = default;
};

#endif
