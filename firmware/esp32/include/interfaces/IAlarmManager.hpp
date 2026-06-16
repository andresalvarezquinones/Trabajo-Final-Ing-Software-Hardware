#ifndef I_ALARM_MANAGER_HPP
#define I_ALARM_MANAGER_HPP

// Interface for the global alarm manager.
//
// isActive() → is there an alarm in progress?
// trigger(source) → activate alarm, recording what triggered it (PIN, RFID, IR)
// clear()   → deactivate (valid PIN or RFID card)
// source()  → what triggered the current alarm (nullptr if inactive)
//
// AlarmManager is a GLOBAL entity shared by both PIN and RFID
// state machines. When deactivating, the source determines
// what credential is accepted (PIN for PIN alarms, RFID card
// for RFID alarms).

class IAlarmManager
{
public:
    virtual bool isActive() const = 0;
    virtual void trigger(const char* source) = 0;
    virtual void clear() = 0;
    virtual void checkTimeout() = 0;
    virtual const char* source() const = 0;
    virtual ~IAlarmManager() = default;
};

#endif
