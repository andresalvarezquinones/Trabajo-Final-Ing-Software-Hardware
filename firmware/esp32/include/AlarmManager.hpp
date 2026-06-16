#ifndef ALARM_MANAGER_HPP
#define ALARM_MANAGER_HPP

#include "interfaces/IAlarmManager.hpp"

class AlarmManager : public IAlarmManager
{
public:
    // Auto-clear timeout: 15 minutes (900000 ms)
    static constexpr unsigned long AUTO_CLEAR_MS = 900000;

    bool isActive() const override
    {
        return _active;
    }
    void trigger(const char* source) override
    {
        _active = true;
        _triggeredAt = millis();
        _source = source;
    }
    void clear() override
    {
        _active = false;
        _triggeredAt = 0;
        _source = nullptr;
    }
    const char* source() const override
    {
        return _source;
    }

    // Call from loop() to auto-clear after timeout
    void checkTimeout() override
    {
        if (_active && millis() - _triggeredAt >= AUTO_CLEAR_MS)
        {
            _active = false;
            _triggeredAt = 0;
            _source = nullptr;
        }
    }

private:
    bool _active = false;
    unsigned long _triggeredAt = 0;
    const char* _source = nullptr;
};

#endif
