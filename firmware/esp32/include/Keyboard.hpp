#ifndef KEYBOARD_HPP
#define KEYBOARD_HPP

#include <Arduino.h>

#include "interfaces/IKeyboard.hpp"

// 4x3 matrix keypad (12 keys: 1-9, *, 0, #).
//
// Row-scanning (rows = outputs) against columns (cols = inputs with
// pullup). When a key is pressed, the corresponding column goes LOW.
// Includes 30ms debounce and single-press detection.
//
// Pin mapping (hardware convention):
//   Rows (outputs): GPIO4, GPIO5, GPIO6, GPIO7
//   Cols (inputs): GPIO15, GPIO16, GPIO17

class Keyboard : public IKeyboard
{
public:
    static constexpr int ROWS = 4;
    static constexpr int COLS = 3;

    Keyboard(const uint8_t rowPins[ROWS], const uint8_t colPins[COLS]);

    // Scan the matrix and return the pressed key, or NO_KEY.
    // Has 30ms debounce and only registers ONE press at a time
    // (must release and press again to get the same key back).
    char readKey();

private:
    uint8_t _rowPins[ROWS];
    uint8_t _colPins[COLS];

    char _lastReturnedKey = NO_KEY;  // last key returned to the program
    char _lastRawReading = NO_KEY;   // last raw scan value
    unsigned long _lastChangeMs = 0; // when the reading last changed
};

#endif // KEYBOARD_HPP
