package com.iot.repositories;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.iot.models.entities.RfidCard;

/**
 * Data access layer for {@link RfidCard} persistence. Provides automatic CRUD via {@link
 * JpaRepository} and a UID lookup used by the firmware validation endpoint.
 */
@Repository
public interface RfidCardRepository extends JpaRepository<RfidCard, String> {

  /** Finds a card by its unique hardware UID, if it exists. */
  Optional<RfidCard> findByUid(String uid);
}
