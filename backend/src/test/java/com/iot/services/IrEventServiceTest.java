package com.iot.services;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.iot.models.entities.IrEvent;
import com.iot.models.enums.AlarmCause;
import com.iot.models.enums.IrAlertType;
import com.iot.repositories.IrEventRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IrEventServiceTest {

  @Mock private IrEventRepository irEventRepository;
  @Mock private AlarmEventService alarmEventService;

  @InjectMocks private IrEventService irEventService;

  @Captor private ArgumentCaptor<IrEvent> eventCaptor;

  @Test
  void processEvent_createsAlarmAndReturnsResponse() {
    IrEvent saved =
        IrEvent.builder()
            .id(1)
            .sensorId("ir_gate")
            .pulseCount(5)
            .doorOpen(false)
            .alertType(IrAlertType.ALARM)
            .cause("IR intrusion — pulses: 5")
            .createdAt(Instant.now())
            .build();

    when(irEventRepository.save(any())).thenReturn(saved);

    IrEventResponse response = irEventService.processEvent("ir_gate", 5);

    assertThat(response.eventId()).isEqualTo(1L);
    assertThat(response.receivedAt()).isNotNull();
  }

  @Test
  void processEvent_createsAlarmWhenPulseCountExceedsThreshold() {
    IrEvent saved =
        IrEvent.builder()
            .id(1)
            .sensorId("ir_gate")
            .pulseCount(3)
            .doorOpen(false)
            .alertType(IrAlertType.ALARM)
            .cause("IR intrusion — pulses: 3")
            .createdAt(Instant.now())
            .build();

    when(irEventRepository.save(any())).thenReturn(saved);

    irEventService.processEvent("ir_gate", 3);

    verify(alarmEventService).createAlarm(AlarmCause.IR_INTRUSION, "IR");
  }

  @Test
  void processEvent_doesNotCreateAlarmWhenBelowThreshold() {
    IrEvent saved =
        IrEvent.builder()
            .id(2)
            .sensorId("ir_gate")
            .pulseCount(2)
            .doorOpen(false)
            .alertType(IrAlertType.ALERT)
            .cause("IR alert — pulses: 2")
            .createdAt(Instant.now())
            .build();

    when(irEventRepository.save(any())).thenReturn(saved);

    irEventService.processEvent("ir_gate", 2);

    verify(alarmEventService, never()).createAlarm(any(AlarmCause.class), any(String.class));
  }

  @Test
  void processEvent_setsCorrectDefaults() {
    when(irEventRepository.save(eventCaptor.capture()))
        .thenAnswer(
            inv -> {
              IrEvent e = eventCaptor.getValue();
              return IrEvent.builder()
                  .id(3)
                  .sensorId(e.getSensorId())
                  .pulseCount(e.getPulseCount())
                  .doorOpen(e.isDoorOpen())
                  .alertType(e.getAlertType())
                  .cause(e.getCause())
                  .createdAt(Instant.now())
                  .build();
            });

    irEventService.processEvent("sensor_a", 7);

    IrEvent captured = eventCaptor.getValue();
    assertThat(captured.getAlertType()).isEqualTo(IrAlertType.ALARM);
    assertThat(captured.isDoorOpen()).isFalse();
    assertThat(captured.getCause()).contains("IR intrusion");
    assertThat(captured.getCause()).contains("7");
  }
}
