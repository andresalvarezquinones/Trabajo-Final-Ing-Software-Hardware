#ifndef BRUTE_FORCE_GUARD_HPP
#define BRUTE_FORCE_GUARD_HPP

#include <Arduino.h>

#include "interfaces/IBruteForceGuard.hpp"

// Sliding-window brute force detector for the local PIN.
//
// Tracks timestamps of consecutive failures within a configurable
// time window. When the count reaches maxAttempts, the guard enters
// a blocked state for blockDurationMs.
//
// The window is sliding: old failures fall out of the window as
// time passes. Only failures within the most recent windowSeconds
// are counted.
//
// This class is 100% local — no network calls, no backend dependency.
// The enforcement happens entirely on the ESP32, matching the DN-037
// architecture decision that brute force protection must work even
// when the backend is unreachable.

class BruteForceGuard : public IBruteForceGuard
{
public:
    static constexpr int MAX_RECORDS = 10;

    BruteForceGuard();

    // Set parameters from SecurityConfig (called once at boot).
    // windowMs   = sliding window for counting failures
    // blockMs    = how long the PIN stays blocked
    void configure(int maxAttempts, unsigned long windowMs, unsigned long blockMs);

    // Register a failed attempt.
    // Prunes old entries outside the window, adds the new timestamp,
    // and checks whether the threshold was reached.
    // Returns true if the PIN should be blocked now.
    bool recordFailure();

    // Is the PIN currently blocked? (blockedUntil in the future)
    bool isBlocked() const;

    // Remaining attempts before blocking (maxAttempts - current count).
    int remainingAttempts() const;

    // Clear all failures and unblock.
    void reset();

    // When does the current block expire? (millis() timestamp).
    // Returns 0 if not blocked.
    unsigned long blockedUntilMs() const;

private:
    unsigned long _failures[MAX_RECORDS];
    int _count = 0;
    int _maxAttempts = 0;
    unsigned long _windowMs = 0;
    unsigned long _blockMs = 0;
    unsigned long _blockedUntil = 0;

    // Remove entries that fell outside the sliding window.
    void _pruneWindow();
};

#endif // BRUTE_FORCE_GUARD_HPP
