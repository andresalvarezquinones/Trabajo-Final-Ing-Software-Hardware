#ifndef IRFID_READER_HPP
#define IRFID_READER_HPP

#include <string>

/// @brief Abstract interface for RFID card readers.
///
/// Implementations detect cards, read their UID, and provide debounce
/// to avoid processing the same card multiple times in quick succession.
class IRfidReader
{
public:
    virtual ~IRfidReader() = default;

    /// Initialises the RFID reader hardware (SPI, RC522).
    virtual void begin() = 0;

    /// Returns true when a card is detected near the reader.
    virtual bool isCardPresent() = 0;

    /// Reads the UID of the detected card.
    /// @return The UID as an uppercase hex string (e.g. "A1B2C3D4"),
    ///         or an empty string if the read failed.
    virtual std::string readUid() = 0;

    /// Sets the minimum time between two identical UID reads.
    /// Reads of the same UID within this window are silently discarded.
    /// @param ms  Debounce window in milliseconds (default 500).
    virtual void setDebounceMs(unsigned long ms) = 0;
};

#endif // IRFID_READER_HPP
