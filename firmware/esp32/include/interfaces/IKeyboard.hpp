#ifndef I_KEYBOARD_HPP
#define I_KEYBOARD_HPP

// All the states need from the keypad: read one key.
// Everything else (pin initialisation, debounce) is internal
// to the real Keyboard and doesn't concern tests.

class IKeyboard
{
public:
    static constexpr char NO_KEY = 0;

    virtual char readKey() = 0;
    virtual ~IKeyboard() = default;
};

#endif
