package com.iot.services;

import org.springframework.stereotype.Service;

import com.iot.models.entities.IrEvent;
import com.iot.models.enums.AlarmCause;
import com.iot.models.enums.IrAlertType;
import com.iot.repositories.IrEventRepository;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class IrEventService {

  private final IrEventRepository irEventRepository;
  private final AlarmEventService alarmEventService;

  static final int INTRUSION_THRESHOLD = 3;

  public IrEventResponse processEvent(String sensorId, int pulseCount) {
    IrEvent event =
        IrEvent.builder()
            .sensorId(sensorId)
            .pulseCount(pulseCount)
            .doorOpen(false)
            .alertType(IrAlertType.ALARM)
            .cause("IR intrusion — pulses: " + pulseCount)
            .build();

    IrEvent saved = irEventRepository.save(event);

    if (pulseCount >= INTRUSION_THRESHOLD) {
      alarmEventService.createAlarm(AlarmCause.IR_INTRUSION, "IR");
    }

    return new IrEventResponse(saved.getId(), saved.getCreatedAt());
  }
}
