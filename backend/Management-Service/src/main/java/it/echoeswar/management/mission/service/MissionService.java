package it.echoeswar.management.mission.service;

import it.echoeswar.management.catalog.entity.Faction;
import it.echoeswar.management.collection.repository.UserCardRepository;
import it.echoeswar.management.credit.entity.CreditTransaction;
import it.echoeswar.management.credit.entity.CreditWallet;
import it.echoeswar.management.credit.enumerated.TransactionType;
import it.echoeswar.management.credit.repository.CreditTransactionRepository;
import it.echoeswar.management.credit.repository.CreditWalletRepository;
import it.echoeswar.management.common.exception.ResourceNotFoundException;
import it.echoeswar.management.deck.entity.Deck;
import it.echoeswar.management.deck.entity.DeckFaction;
import it.echoeswar.management.deck.enumerated.DeckType;
import it.echoeswar.management.deck.repository.DeckFactionRepository;
import it.echoeswar.management.deck.repository.DeckRepository;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.mission.entity.Mission;
import it.echoeswar.management.mission.entity.UserMission;
import it.echoeswar.management.mission.entity.UserMissionId;
import it.echoeswar.management.mission.enumerator.MissionCode;
import it.echoeswar.management.mission.payload.response.MissionResponse;
import it.echoeswar.management.mission.repository.MissionRepository;
import it.echoeswar.management.mission.repository.UserMissionRepository;
import it.echoeswar.management.user.entity.User;
import it.echoeswar.management.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Calculates and persists the account-wide mission state.
 *
 * <p>Every domain event updates all missions that can be affected by it. This is intentional:
 * cumulative missions are independent and one completed match can advance several of them at
 * once. The user row is locked in UUID order before the progress rows are changed, which makes
 * concurrent matches, deck creations, trades, and collection updates deterministic.</p>
 */
@Service
@RequiredArgsConstructor
public class MissionService {

    private final MissionRepository missionRepository;
    private final UserMissionRepository userMissionRepository;
    private final UserRepository userRepository;
    private final UserCardRepository userCardRepository;
    private final DeckRepository deckRepository;
    private final DeckFactionRepository deckFactionRepository;
    private final MatchRepository matchRepository;
    private final CreditWalletRepository creditWalletRepository;
    private final CreditTransactionRepository creditTransactionRepository;
    private final Clock clock;

    /** Returns the twelve active missions with progress for one authenticated account. */
    @Transactional(readOnly = true)
    public List<MissionResponse> getMissions(UUID userId) {
        requireUserId(userId);
        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException("User", "id", userId);
        }
        Map<Long, UserMission> progressByMissionId = userMissionRepository.findAllByUserId(userId)
                .stream()
                .collect(Collectors.toMap(
                        userMission -> userMission.getMission().getId(),
                        userMission -> userMission,
                        (first, ignored) -> first
                ));

        return missionRepository.findAllByActiveTrueOrderByIdAsc()
                .stream()
                .map(mission -> MissionResponse.from(mission, progressByMissionId.get(mission.getId())))
                .toList();
    }

    /** Recalculates every match-related mission after a match has been completed. */
    @Transactional
    public void recordCompletedMatch(Match match) {
        validateCompletedMatch(match);

        Challenge challenge = match.getChallenge();
        UUID challengerId = challenge.getChallengerUser().getId();
        UUID challengedId = challenge.getChallengedUser().getId();
        if (challengerId.equals(challengedId)) {
            throw new IllegalArgumentException("A match must have two distinct players.");
        }

        Map<UUID, User> users = lockUsers(List.of(challengerId, challengedId));
        Map<MissionCode, Mission> missions = activeMissions();
        Map<UUID, CreditWallet> lockedWallets = new HashMap<>();

        for (UUID userId : users.keySet()) {
            MatchSummary summary = summarizeMatches(userId, match);
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.FIRST_DUEL),
                    summary.wins(),
                    0,
                    summary.wins() >= 2,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.STRATEGY_CHANGE),
                    summary.played(),
                    summary.playedCombinations().size(),
                    summary.played() >= 3 && summary.playedCombinations().size() >= 2,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.REMATCH),
                    summary.currentWinAfterPreviousLoss() ? 1 : 0,
                    0,
                    summary.currentWinAfterPreviousLoss(),
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.VICTORY_HUNTER),
                    summary.maximumWinsWithOneDeck(),
                    0,
                    summary.maximumWinsWithOneDeck() >= 3,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.BROKEN_BALANCE),
                    summary.winningCombinations().size(),
                    0,
                    summary.winningCombinations().size() >= 3,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.TIRELESS_STRATEGIST),
                    summary.maximumWinsWithOneCustomDeck(),
                    0,
                    summary.maximumWinsWithOneCustomDeck() >= 5,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.MASTER_OF_COMBINATIONS),
                    summary.winningCombinations().size(),
                    0,
                    summary.winningCombinations().size() >= 4,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.ARENA_DOMINATOR),
                    summary.wins(),
                    0,
                    summary.wins() >= 20,
                    lockedWallets
            );
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.RESONANT_LEGEND),
                    summary.winningCombinations().size(),
                    0,
                    summary.winningCombinations().size() >= 6,
                    lockedWallets
            );
        }
    }

    /** Recalculates the mission that counts distinct valid custom-deck combinations. */
    @Transactional
    public void recordValidCustomDeckCreated(UUID userId) {
        requireUserId(userId);
        User user = lockUsers(List.of(userId)).get(userId);
        Map<MissionCode, Mission> missions = activeMissions();

        List<Deck> customDecks = deckRepository.findAllByUserIdAndDeckType(userId, DeckType.CUSTOM);
        Set<String> combinations = combinationsForDecks(customDecks);
        Map<UUID, CreditWallet> lockedWallets = new HashMap<>();
        updateMission(
                user,
                missions.get(MissionCode.ARCHITECT_OF_ECHOES),
                combinations.size(),
                0,
                combinations.size() >= 2,
                lockedWallets
        );
    }

    /** Recalculates collection ownership after cards are added or transferred. */
    @Transactional
    public void recordCollectionChanged(UUID userId) {
        requireUserId(userId);
        User user = lockUsers(List.of(userId)).get(userId);
        Map<MissionCode, Mission> missions = activeMissions();
        long distinctCards = userCardRepository.countDistinctCardsByUserId(userId);
        updateMission(
                user,
                missions.get(MissionCode.COLLECTOR),
                distinctCards,
                0,
                distinctCards >= 12,
                new HashMap<>()
        );
    }

    /** Advances the pact and collection missions for both sides of a completed trade. */
    @Transactional
    public void recordCompletedTrade(UUID senderId, UUID recipientId) {
        requireUserId(senderId);
        requireUserId(recipientId);
        if (senderId.equals(recipientId)) {
            throw new IllegalArgumentException("A completed trade must have two distinct users.");
        }

        Map<UUID, User> users = lockUsers(List.of(senderId, recipientId));
        Map<MissionCode, Mission> missions = activeMissions();
        Map<UUID, CreditWallet> lockedWallets = new HashMap<>();
        for (UUID userId : users.keySet()) {
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.FIRST_PACT),
                    1,
                    0,
                    true,
                    lockedWallets
            );
            long distinctCards = userCardRepository.countDistinctCardsByUserId(userId);
            updateMission(
                    users.get(userId),
                    missions.get(MissionCode.COLLECTOR),
                    distinctCards,
                    0,
                    distinctCards >= 12,
                    lockedWallets
            );
        }
    }

    private Map<MissionCode, Mission> activeMissions() {
        Map<MissionCode, Mission> missions = new EnumMap<>(MissionCode.class);
        for (Mission mission : missionRepository.findAllByActiveTrueOrderByIdAsc()) {
            try {
                missions.put(MissionCode.valueOf(mission.getCode()), mission);
            } catch (IllegalArgumentException ignored) {
                // An unrelated active catalog extension must not break existing mission events.
            }
        }
        return missions;
    }

    private void updateMission(
            User user,
            Mission mission,
            long progress,
            long secondaryProgress,
            boolean complete,
            Map<UUID, CreditWallet> lockedWallets
    ) {
        if (mission == null) {
            return;
        }

        UserMissionId id = new UserMissionId(user.getId(), mission.getId());
        UserMission userMission = userMissionRepository.findByIdForUpdate(id)
                .orElseGet(() -> UserMission.builder()
                        .id(id)
                        .user(user)
                        .mission(mission)
                        .build());

        if (userMission.getCompletedAt() != null) {
            return;
        }

        userMission.setProgress(Math.max(
                userMission.getProgress(),
                Math.min(Math.max(progress, 0), mission.getTargetProgress())
        ));
        userMission.setSecondaryProgress(Math.max(
                userMission.getSecondaryProgress(),
                Math.min(Math.max(secondaryProgress, 0), mission.getSecondaryTargetProgress())
        ));

        if (complete) {
            userMission.setProgress(Math.max(userMission.getProgress(), mission.getTargetProgress()));
            userMission.setSecondaryProgress(Math.max(
                    userMission.getSecondaryProgress(),
                    mission.getSecondaryTargetProgress()
            ));
            userMission.setCompletedAt(clock.instant());
            userMissionRepository.save(userMission);
            awardMission(mission, user.getId(), lockedWallets);
        } else {
            userMissionRepository.save(userMission);
        }
    }

    private void awardMission(
            Mission mission,
            UUID userId,
            Map<UUID, CreditWallet> lockedWallets
    ) {
        CreditWallet wallet = lockedWallets.computeIfAbsent(
                userId,
                id -> creditWalletRepository.findByUserIdForUpdate(id)
                        .orElseThrow(() -> new IllegalStateException(
                                "Credit wallet not found for mission reward: " + id
                        ))
        );
        wallet.setBalance(Math.addExact(wallet.getBalance(), mission.getRewardCredits()));
        creditTransactionRepository.saveAndFlush(
                CreditTransaction.builder()
                        .wallet(wallet)
                        .amount(mission.getRewardCredits())
                        .transactionType(TransactionType.MISSION_REWARD)
                        .description("Mission reward for " + mission.getCode() + ".")
                        .build()
        );
    }

    private MatchSummary summarizeMatches(UUID userId, Match currentMatch) {
        List<Match> matches = new ArrayList<>(
                matchRepository.findAllCompletedByParticipantId(userId, MatchStatus.COMPLETED)
        );
        if (matches.stream().noneMatch(match -> currentMatch.getId().equals(match.getId()))) {
            matches.add(currentMatch);
        }

        Set<Long> deckIds = matches.stream()
                .map(match -> deckForPlayer(match.getChallenge(), userId))
                .filter(deck -> deck != null && deck.getId() != null)
                .map(Deck::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Map<Long, String> combinationsByDeckId = combinationsForDeckIds(deckIds);

        long played = 0;
        long wins = 0;
        Set<String> playedCombinations = new LinkedHashSet<>();
        Set<String> winningCombinations = new LinkedHashSet<>();
        Map<Long, Long> winsByDeck = new HashMap<>();
        Map<Long, Long> winsByCustomDeck = new HashMap<>();
        boolean currentWin = false;
        boolean currentWinAfterPreviousLoss = false;

        for (Match match : matches) {
            if (match.getStatus() != MatchStatus.COMPLETED || match.getResult() == null) {
                continue;
            }

            played++;
            Deck deck = deckForPlayer(match.getChallenge(), userId);
            String combination = deck == null ? null : combinationsByDeckId.get(deck.getId());
            if (combination != null) {
                playedCombinations.add(combination);
            }

            boolean win = match.getWinnerUser() != null
                    && userId.equals(match.getWinnerUser().getId());
            boolean loss = !win && match.getResult() != MatchResult.DRAW;
            if (win) {
                wins++;
                if (combination != null) {
                    winningCombinations.add(combination);
                }
                if (deck != null && deck.getId() != null) {
                    winsByDeck.merge(deck.getId(), 1L, Long::sum);
                    if (deck.getDeckType() == DeckType.CUSTOM) {
                        winsByCustomDeck.merge(deck.getId(), 1L, Long::sum);
                    }
                }
            }

            if (match.getId().equals(currentMatch.getId())) {
                currentWin = win;
                if (win) {
                    currentWinAfterPreviousLoss = matches.stream()
                            .filter(previous -> !previous.getId().equals(currentMatch.getId()))
                            .filter(previous -> isBeforeCurrent(previous, currentMatch))
                            .anyMatch(previous -> isLossFor(previous, userId));
                }
            }
        }

        return new MatchSummary(
                played,
                wins,
                playedCombinations,
                winningCombinations,
                maximum(winsByDeck),
                maximum(winsByCustomDeck),
                currentWin && currentWinAfterPreviousLoss
        );
    }

    private boolean isBeforeCurrent(Match previous, Match current) {
        if (previous.getEndedAt() != null && current.getEndedAt() != null) {
            int timeComparison = previous.getEndedAt().compareTo(current.getEndedAt());
            if (timeComparison != 0) {
                return timeComparison < 0;
            }
        }
        return previous.getId() != null
                && current.getId() != null
                && previous.getId() < current.getId();
    }

    private boolean isLossFor(Match match, UUID userId) {
        return match.getStatus() == MatchStatus.COMPLETED
                && match.getResult() != null
                && match.getResult() != MatchResult.DRAW
                && (match.getWinnerUser() == null || !userId.equals(match.getWinnerUser().getId()));
    }

    private long maximum(Map<Long, Long> values) {
        return values.values().stream().mapToLong(Long::longValue).max().orElse(0L);
    }

    private Deck deckForPlayer(Challenge challenge, UUID userId) {
        if (challenge == null || userId == null) {
            return null;
        }
        if (challenge.getChallengerUser() != null
                && userId.equals(challenge.getChallengerUser().getId())) {
            return challenge.getChallengerDeck();
        }
        if (challenge.getChallengedUser() != null
                && userId.equals(challenge.getChallengedUser().getId())) {
            return challenge.getChallengedDeck();
        }
        return null;
    }

    private Set<String> combinationsForDecks(Collection<Deck> decks) {
        Set<Long> deckIds = decks.stream()
                .map(Deck::getId)
                .filter(id -> id != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        return new HashSet<>(combinationsForDeckIds(deckIds).values());
    }

    private Map<Long, String> combinationsForDeckIds(Collection<Long> deckIds) {
        if (deckIds.isEmpty()) {
            return Map.of();
        }

        Map<Long, List<String>> codesByDeckId = new LinkedHashMap<>();
        for (DeckFaction deckFaction : deckFactionRepository.findAllByDeckIdInWithFactionDetails(deckIds)) {
            Faction faction = deckFaction.getFaction();
            String code = faction == null || faction.getCode() == null
                    ? String.valueOf(deckFaction.getId().getFactionId())
                    : faction.getCode().name();
            codesByDeckId
                    .computeIfAbsent(deckFaction.getId().getDeckId(), ignored -> new ArrayList<>())
                    .add(code);
        }

        return codesByDeckId.entrySet().stream()
                .collect(Collectors.toMap(
                        Map.Entry::getKey,
                        entry -> entry.getValue().stream().distinct().sorted().collect(Collectors.joining("+")),
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
    }

    private Map<UUID, User> lockUsers(Collection<UUID> userIds) {
        return userIds.stream()
                .distinct()
                .sorted(Comparator.comparing(UUID::toString))
                .collect(Collectors.toMap(
                        userId -> userId,
                        userId -> userRepository.findByIdForUpdate(userId)
                                .orElseThrow(() -> new IllegalStateException(
                                        "User not found while updating missions: " + userId
                                )),
                        (first, ignored) -> first,
                        LinkedHashMap::new
                ));
    }

    private void validateCompletedMatch(Match match) {
        if (match == null || match.getId() == null || match.getStatus() != MatchStatus.COMPLETED
                || match.getResult() == null || match.getChallenge() == null
                || match.getChallenge().getChallengerUser() == null
                || match.getChallenge().getChallengedUser() == null
                || match.getChallenge().getChallengerUser().getId() == null
                || match.getChallenge().getChallengedUser().getId() == null) {
            throw new IllegalArgumentException("A completed match with two players is required.");
        }
    }

    private void requireUserId(UUID userId) {
        if (userId == null) {
            throw new IllegalArgumentException("An authenticated user is required.");
        }
    }

    private record MatchSummary(
            long played,
            long wins,
            Set<String> playedCombinations,
            Set<String> winningCombinations,
            long maximumWinsWithOneDeck,
            long maximumWinsWithOneCustomDeck,
            boolean currentWinAfterPreviousLoss
    ) {
    }

}
