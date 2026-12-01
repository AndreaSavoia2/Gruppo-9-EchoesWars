package it.echoeswar.management.collection.service;


import it.echoeswar.management.catalog.payload.response.CardResponse;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.common.utils.BuildPageableResponse;
import it.echoeswar.management.mission.service.MissionService;
import it.echoeswar.management.security.userdetails.CustomUserDetails;
import it.echoeswar.management.user.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

/**
 * Application service for reading a card collection for the principal authenticated by the web layer.
 *
 * <p>It obtains the owner ID from {@link CustomUserDetails} instead of accepting a separate user ID.
 * The caller must therefore supply a trusted security principal.</p>
 */
@Service
public class UserCardService {

    private final UserCardRepository userCardRepository;
    private final UserRepository userRepository;
    private final MissionService missionService;

    @Autowired
    public UserCardService(
            UserCardRepository userCardRepository,
            UserRepository userRepository,
            MissionService missionService
    ) {
        this.userCardRepository = userCardRepository;
        this.userRepository = userRepository;
        this.missionService = missionService;
    }

    /** Backward-compatible constructor for callers that only need collection reads and writes. */
    public UserCardService(
            UserCardRepository userCardRepository,
            UserRepository userRepository
    ) {
        this(userCardRepository, userRepository, null);
    }

    /**
     * Retrieves one zero-based page of cards owned by the authenticated user.
     *
     * <p>The read-only transaction stays open while each {@code UserCard} is mapped to a
     * {@link CardResponse}, allowing its lazily loaded card, faction, school, and tier to
     * be read. The returned map contains a {@code content} list of collection responses plus
     * {@code totalPages}, {@code totalElements}, and {@code currentPage}.</p>
     *
     * @param customUserDetails trusted authenticated principal whose collection is requested
     * @param pageNumber zero-based page index
     * @param pageSize maximum number of collection entries in the page; must be positive
     * @param sortBy Spring Data property used for sorting; nested properties such as
     *               {@code card.nameIt} are supported
     * @param direction sort direction, either {@code ASC} or {@code DESC}, case-insensitively
     * @return collection page content and pagination metadata
     * @throws ResourceNotFoundException if the principal's user no longer exists
     * @throws IllegalArgumentException if pagination values or {@code direction} are invalid
     * @throws org.springframework.data.core.PropertyReferenceException if {@code sortBy} cannot
     *         be resolved by Spring Data
     */
    @Transactional(readOnly = true)
    public Map<String, Object> getUserCollection(CustomUserDetails customUserDetails,
                                                 int pageNumber,
                                                 int pageSize,
                                                 String sortBy,
                                                 String direction){
        Pageable pageable = PageRequest.of(
                pageNumber,
                pageSize,
                Sort.Direction.valueOf(direction.toUpperCase()),
                sortBy);

        return BuildPageableResponse.buildPage(
                userCardRepository.findAllByUserId(customUserDetails.getId(), pageable)
                        .map(CardResponse::from));

    }

    /**
     * Credits the collection with copies obtained from an opening or another reward.
     *
     * <p>Each quantity is applied using an atomic UPSERT: if the row exists, it is incremented;
     * otherwise, it is created. The method participates in the caller's transaction.</p>
     *
     * @param userId collection owner
     * @param cardQuantities quantities to add, grouped by card identifier
     */
    @Transactional
    public void addCardsToCollection(UUID userId, Map<Long, Integer> cardQuantities) {
        cardQuantities.forEach((cardId, quantity) -> {
            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("Card quantity must be positive.");
            }

            // The UPSERT prevents copy loss when multiple flows update the same card.
            userCardRepository.incrementQuantity(userId, cardId, quantity);
        });

        if (missionService != null) {
            missionService.recordCollectionChanged(userId);
        }
    }

}
