#ifndef STATE_TIMING_HPP
#define STATE_TIMING_HPP

// Shared timing constants for PIN state machine.
// Extracted to a header so tests can #include all state .cpp
// files without redefinition errors.
//
// All states that need PIN_LENGTH or INPUT_TIMEOUT_MS
// should include this header instead of defining their own.

inline constexpr int PIN_LENGTH = 4;

// How long to wait for the next key before clearing the buffer (ms)
inline constexpr unsigned long INPUT_TIMEOUT_MS = 10000;

#endif
