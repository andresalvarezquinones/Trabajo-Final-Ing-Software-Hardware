#include "Keyboard.hpp"

// Minimum time a key must be stable (no bouncing) before it is
// considered a valid press. 30ms works well with cheap membrane
// keypads; for mechanical keypads it could be lowered to 15ms.
constexpr unsigned long DEBOUNCE_MS = 30;

// Physical row×column → key mapping.
// Must match how the keypad is wired to the ESP32.
// If row 0 has keys 1-2-3 but wired in a different column order,
// adjust this map.
const char KEY_MAP[Keyboard::ROWS][Keyboard::COLS] = {
    {'1', '2', '3'}, {'4', '5', '6'}, {'7', '8', '9'}, {'*', '0', '#'}};

Keyboard::Keyboard(const uint8_t rowPins[ROWS], const uint8_t colPins[COLS])
{
    // Configure rows as outputs: the ESP32 will pull them LOW
    // one by one to scan the matrix.
    for (int i = 0; i < ROWS; i++)
    {
        _rowPins[i] = rowPins[i];
        pinMode(_rowPins[i], OUTPUT);
    }

    // Configure columns as inputs with internal pullup.
    // At rest, all columns are HIGH.
    // When a key is pressed, the column connects to the row
    // (which is LOW) and the column goes LOW.
    for (int i = 0; i < COLS; i++)
    {
        _colPins[i] = colPins[i];
        pinMode(_colPins[i], INPUT_PULLUP);
    }
}

char Keyboard::readKey()
{
    // ── STEP 1: MATRIX SCAN ──
    //
    // Set all rows HIGH, then activate ONE row at a time by
    // pulling it LOW. If that row has a pressed key, the
    // corresponding column reads LOW.
    //
    // It's like asking each row: "any button pressed?"
    // and the row answers by which column is active.
    char currentKey = NO_KEY;

    for (int row = 0; row < ROWS; row++)
    {
        // All rows HIGH (inactive)
        for (int i = 0; i < ROWS; i++) digitalWrite(_rowPins[i], HIGH);

        // Activate ONLY the current row: pull it LOW
        digitalWrite(_rowPins[row], LOW);

        // Read all 3 columns of this row
        for (int col = 0; col < COLS; col++)
        {
            // Column LOW means connection: the key is pressed
            if (digitalRead(_colPins[col]) == LOW)
                currentKey = KEY_MAP[row][col];
        }
    }

    // ── STEP 2: DEBOUNCE + SINGLE PRESS ──
    //
    // Physical keypads "bounce" when pressed: they make and break
    // contact several times in milliseconds. Debounce waits 30ms
    // for the reading to stabilise.
    //
    // Additionally, _lastReturnedKey ensures each press registers
    // ONLY ONCE. Holding the key down returns the key once, then
    // returns NO_KEY until released and pressed again.
    unsigned long now = millis();

    // If the scan reading changed, reset the debounce timer
    if (currentKey != _lastRawReading)
    {
        _lastRawReading = currentKey;
        _lastChangeMs = now;
    }

    // If the reading has been stable for at least DEBOUNCE_MS...
    if ((now - _lastChangeMs) >= DEBOUNCE_MS)
    {
        // ...and it's DIFFERENT from the last one we returned...
        if (currentKey != _lastReturnedKey)
        {
            _lastReturnedKey = currentKey;

            // ...and there really is a key pressed, return it
            if (currentKey != NO_KEY)
                return currentKey;
        }
    }

    // In any other case: nothing new to report
    return NO_KEY;
}
