#ifndef ARDUINO_H
#define ARDUINO_H

#include <cstdint>
#include <cstdio>

// Minimal stub for native compilation.
// Replaces the real Arduino.h so tests compile on the PC.

class SerialClass
{
public:
    void print(const char* s)
    {
        (void)s;
    }
    void print(uint8_t i)
    {
        (void)i;
    }
    void println() {}
    void println(const char* s)
    {
        (void)s;
    }
    void println(int i)
    {
        (void)i;
    }
    void println(unsigned long i)
    {
        (void)i;
    }
};

static SerialClass Serial;

// ── Pin constants ──────────────────────────────────────────────────────────

#define LOW  0
#define HIGH 1

#define INPUT        0
#define OUTPUT       1
#define INPUT_PULLUP 2

// ── Mock time ────────────────────────────────────────────────────────────────
// Tests can set mockMillisValue to control time.

inline unsigned long& mockMillisValue()
{
    static unsigned long v = 0;
    return v;
}

inline unsigned long millis()
{
    return mockMillisValue();
}

// ── Mock digital pins ────────────────────────────────────────────────────────
// Tests can set mockDigitalReadValue to control what digitalRead returns.

inline int& mockDigitalReadValue()
{
    static int v = LOW;
    return v;
}

inline int digitalRead(uint8_t pin)
{
    (void)pin;
    return mockDigitalReadValue();
}

inline void pinMode(uint8_t pin, uint8_t mode)
{
    (void)pin;
    (void)mode;
}

#endif // ARDUINO_H
