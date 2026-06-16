package com.iot.repositories;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import com.iot.models.entities.NotificationLog;

public interface NotificationLogRepository extends JpaRepository<NotificationLog, Integer> {

  Page<NotificationLog> findAllByOrderBySentAtDesc(Pageable pageable);
}
