package com.iot.models.entities;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import org.hibernate.annotations.CreationTimestamp;

import com.iot.models.enums.IrAlertType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "ir_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IrEvent {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Integer id;

  @Column(name = "sensor_id", nullable = false, length = 50)
  private String sensorId;

  @Column(name = "pulse_count", nullable = false)
  private int pulseCount;

  @Column(name = "door_open", nullable = false)
  private boolean doorOpen;

  @Enumerated(EnumType.STRING)
  @Column(name = "alert_type", nullable = false, length = 10)
  private IrAlertType alertType;

  @Column(name = "cause", nullable = false, length = 255)
  private String cause;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;
}
