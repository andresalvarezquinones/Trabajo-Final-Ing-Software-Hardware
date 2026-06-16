#include "BruteForceGuard.hpp"

BruteForceGuard::BruteForceGuard()
{
    reset();
}

void BruteForceGuard::configure(int maxAttempts, unsigned long windowMs, unsigned long blockMs)
{
    _maxAttempts = maxAttempts;
    _windowMs = windowMs;
    _blockMs = blockMs;
}

// ── _pruneWindow() ──────────────────────────────────────────────────────────
// Removes all failure timestamps that are outside the sliding window
// (older than _windowMs from now). This keeps only the relevant
// failures when counting toward the threshold.

void BruteForceGuard::_pruneWindow()
{
    unsigned long now = millis();

    // — SAFE CUTOFF —
    // So it doesnt break when the sistem has'n been on for >45s
    unsigned long cutoff;
    if (now >= _windowMs)
        cutoff = now - _windowMs;
    else
        cutoff = 0;

    int writeIdx = 0;

    for (int i = 0; i < _count; i++)
    {
        // Keep entries that are still inside the window
        if (_failures[i] > cutoff)
        {
            if (writeIdx != i)
                _failures[writeIdx] = _failures[i];
            writeIdx++;
        }
    }

    _count = writeIdx;
}

// ── recordFailure() ─────────────────────────────────────────────────────────
// Called after every INVALID_PIN result.
//
// 1. Prune old entries from the sliding window.
// 2. Add the current timestamp.
// 3. If count >= maxAttempts, set blockedUntil = now + blockMs.
//
// Returns true when the threshold is reached (PIN should be blocked).

bool BruteForceGuard::recordFailure()
{
    _pruneWindow();

    // Add current failure timestamp (ring buffer with overflow at MAX_RECORDS)
    if (_count < MAX_RECORDS)
    {
        _failures[_count] = millis();
        _count++;
    }
    else
    {
        // Ring-buffer eviction: oldest entry is overwritten
        for (int i = 1; i < MAX_RECORDS; i++) _failures[i - 1] = _failures[i];
        _failures[MAX_RECORDS - 1] = millis();
    }

    // Check threshold
    if (_count >= _maxAttempts)
    {
        _blockedUntil = millis() + _blockMs;
        return true;
    }

    return false;
}

bool BruteForceGuard::isBlocked() const
{
    return millis() < _blockedUntil;
}

int BruteForceGuard::remainingAttempts() const
{
    int remaining = _maxAttempts - _count;
    return remaining > 0 ? remaining : 0;
}

void BruteForceGuard::reset()
{
    _count = 0;
    _blockedUntil = 0;
}

unsigned long BruteForceGuard::blockedUntilMs() const
{
    return _blockedUntil;
}
