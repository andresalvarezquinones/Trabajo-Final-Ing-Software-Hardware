package com.iot.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.PinCredential;

@Repository
public interface PinCredentialRepository extends JpaRepository<PinCredential, Integer> {

  Optional<PinCredential> findByActive(boolean active);

  /**
   * Returns all inactive PIN credentials for historical analysis.
   *
   * <p>Used by the PIN security service to calculate average lifespan in Java.
   *
   * @return list of inactive PIN credentials
   */
  @Query("SELECT p FROM PinCredential p WHERE p.active = false")
  List<PinCredential> findInactivePins();
}
