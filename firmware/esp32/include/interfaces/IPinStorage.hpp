#ifndef I_PIN_STORAGE_HPP
#define I_PIN_STORAGE_HPP

#include <string>

// Interfaz para persistencia del PIN en NVS.
// loadPin() devuelve el PIN guardado (o el default si no existe).
// savePin() escribe un nuevo PIN.
//
// El PinStorage real usa Preferences (Arduino NVS API).
// El mock usa un std::string en memoria.

class IPinStorage
{
public:
    virtual std::string loadPin(const std::string& defaultPin) = 0;
    virtual void savePin(const std::string& pin) = 0;
    virtual ~IPinStorage() = default;
};

#endif
