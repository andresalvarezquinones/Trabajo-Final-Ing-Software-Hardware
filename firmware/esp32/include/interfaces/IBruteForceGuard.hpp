#ifndef I_BRUTE_FORCE_GUARD_HPP
#define I_BRUTE_FORCE_GUARD_HPP

// Interface for the brute-force detector (sliding window).
//
// recordFailure() records a failed attempt and returns true if
// the lockout threshold was reached.
// isBlocked() checks if the PIN is currently blocked.
// reset() clears everything (successful access or block over).
// blockedUntilMs() returns the timestamp when the block expires.
// remainingAttempts() tells how many tries remain before lockout.
//
// The real BruteForceGuard uses millis() internally for the sliding
// window. That's fine — the guard is hardware-dependent and tested
// in integration. States only ask "am I blocked?"

class IBruteForceGuard
{
public:
    virtual bool recordFailure() = 0;
    virtual bool isBlocked() const = 0;
    virtual void reset() = 0;
    virtual unsigned long blockedUntilMs() const = 0;
    virtual int remainingAttempts() const = 0;
    virtual ~IBruteForceGuard() = default;
};

#endif
