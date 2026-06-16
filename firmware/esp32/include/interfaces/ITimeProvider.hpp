#ifndef I_TIME_PROVIDER_HPP
#define I_TIME_PROVIDER_HPP

// How we know "what time it is" without coupling to Arduino's millis().
//
// States need to measure timeouts (30s PIN_OK window, 15min block, etc.).
// If they called millis() directly, we couldn't test them on the native PC.
// This interface is the solution: inject an ITimeProvider and use
// MockTimeProvider in tests, which advances time without waiting.
//
// See: guia-refactor-state-pattern.md section 4

class ITimeProvider
{
public:
    virtual unsigned long now() = 0;
    virtual ~ITimeProvider() = default;
};

#endif
