package com.iot.services;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import com.iot.exceptions.DuplicateUidException;
import com.iot.exceptions.NotFoundException;
import com.iot.models.entities.RfidCard;
import com.iot.repositories.RfidCardRepository;

import lombok.RequiredArgsConstructor;

/**
 * Service layer for RFID card management (CRUD).
 *
 * <p>Handles listing registered cards, registering new cards, and deactivating (soft-delete)
 * existing cards. Deactivated cards persist in the database but are no longer authorised for access
 * — the {@link RfidValidationService} filters them out via {@link RfidCard#isActive()}.
 */
@Service
@RequiredArgsConstructor
public class RfidCardService {

  private final RfidCardRepository rfidCardRepository;

  /**
   * Returns a paginated page of registered RFID cards ordered by creation date descending.
   *
   * @param pageable pagination parameters
   * @return page of card response DTOs
   */
  public Page<RfidCardResponse> getCards(Pageable pageable) {
    return rfidCardRepository.findAll(pageable).map(RfidCardResponse::fromEntity);
  }

  /**
   * Registers a new RFID card with {@code active = true}.
   *
   * @param uid unique hardware identifier of the card
   * @param description human-readable owner identifier
   * @return the newly created card response
   * @throws DuplicateUidException if a card with this UID already exists
   */
  public RfidCardResponse createCard(String uid, String description) {
    if (rfidCardRepository.existsById(uid)) {
      throw new DuplicateUidException("A card with this UID is already registered");
    }

    RfidCard card = RfidCard.builder().uid(uid).description(description).active(true).build();

    return RfidCardResponse.fromEntity(rfidCardRepository.save(card));
  }

  /**
   * Deactivates (soft-deletes) an RFID card so it is no longer authorised for access.
   *
   * <p>The card record persists in the database with {@code active = false}. The {@code updatedAt}
   * timestamp is automatically managed by Hibernate's {@code @UpdateTimestamp}.
   *
   * @param uid the UID of the card to deactivate
   * @return the updated card response with {@code active = false}
   * @throws NotFoundException if no card exists with the given UID
   */
  public RfidCardResponse deactivateCard(String uid) {
    RfidCard card =
        rfidCardRepository
            .findByUid(uid)
            .orElseThrow(() -> new NotFoundException("No card found with UID: " + uid));

    card.setActive(false);
    return RfidCardResponse.fromEntity(rfidCardRepository.save(card));
  }
}
