package it.echoeswar.management.game.simulator;

import tools.jackson.databind.JsonNode;
import it.echoeswar.management.credit.service.MatchCreditRewardService;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.entity.PlayerRating;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.matchmaking.EloRatingCalculator;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.mission.service.MissionService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/**
 * Runs simulations outside creation transactions and persists their outcome in a second transaction.
 *
 * <p>Execution has three explicit phases: a short transaction locks a pending match and changes
 * it to RUNNING while reading its immutable snapshot; the engine runs without a database
 * transaction; a second transaction stores the result, replay, ratings, mission progress, and
 * credits. If any phase fails, a final locked transition records FAILED unless another worker has
 * already completed the match.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MatchExecutionService {

    private final MatchRepository matchRepository;
    private final PlayerRatingRepository playerRatingRepository;
    private final MatchmakingProperties matchmakingProperties;
    private final SimulationService simulationService;
    private final MatchCreditRewardService matchCreditRewardService;
    private final MissionService missionService;
    private final TransactionTemplate transactionTemplate;

    /**
     * Starts the asynchronous execution of a match already confirmed by the matchmaking commit.
     * The method is called only after commit by both automatic matchmaking and friend challenges.
     *
     * @param matchId identifier of the pending match to execute
     */
    @Async("matchExecutionExecutor")
    public void executeAsync(Long matchId) {
        try {
            // Claiming is transactional: only the worker that changes PENDING to RUNNING receives
            // the snapshot and is allowed to invoke the engine.
            JsonNode inputSnapshot = transactionTemplate.execute(
                    transactionStatus -> claimExecution(matchId)
            );
            if (inputSnapshot == null) {
                return;
            }

            // The engine is invoked outside any database transaction so simulation time does not
            // keep database locks open.
            SimulationResult simulationResult = simulationService.simulate(inputSnapshot);
            // Completion and all idempotent side effects are committed together.
            transactionTemplate.executeWithoutResult(
                    transactionStatus -> completeExecution(matchId, simulationResult)
            );
        } catch (RuntimeException exception) {
            log.warn("Match simulation {} did not complete: {}", matchId, exception.getMessage());
            transactionTemplate.executeWithoutResult(
                    transactionStatus -> failExecution(matchId, exception)
            );
        }
    }

    /** Claims a pending match and returns its immutable engine input, or null when it is unavailable. */
    private JsonNode claimExecution(Long matchId) {
        Match match = matchRepository.findByIdForUpdateWithChallenge(matchId).orElse(null);
        if (match == null || match.getStatus() != MatchStatus.PENDING) {
            return null;
        }

        JsonNode inputSnapshot = match.getChallenge().getInputSnapshot();
        if (inputSnapshot == null) {
            match.setStatus(MatchStatus.FAILED);
            match.setFailureReason("The match input snapshot is not available.");
            match.setEndedAt(LocalDateTime.now());
            return null;
        }

        match.setStatus(MatchStatus.RUNNING);
        match.setStartedAt(LocalDateTime.now());
        return inputSnapshot;
    }

    /** Persists a successful engine result and applies completion side effects exactly once. */
    private void completeExecution(Long matchId, SimulationResult simulationResult) {
        Match match = matchRepository.findByIdForUpdateWithChallenge(matchId).orElse(null);
        if (match == null || match.getStatus() != MatchStatus.RUNNING) {
            return;
        }

        Challenge challenge = match.getChallenge();
        match.setResult(simulationResult.result());
        match.setWinnerUser(resolveWinner(challenge, simulationResult.result()));
        match.setPlayerOneFinalLife(simulationResult.playerOneFinalLife());
        match.setPlayerTwoFinalLife(simulationResult.playerTwoFinalLife());
        match.setTotalRounds(simulationResult.totalRounds());
        match.setReplay(simulationResult.replay());
        match.setEngineVersion(simulationResult.engineVersion());
        match.setStatus(MatchStatus.COMPLETED);
        match.setEndedAt(LocalDateTime.now());

        applyRatingsOnce(match, challenge);
        // Mission progress and mission rewards are part of the same completion transaction.
        // The null guard keeps lightweight unit tests that construct this service manually
        // compatible; Spring always injects the service in the application.
        if (missionService != null) {
            missionService.recordCompletedMatch(match);
        }
        matchCreditRewardService.awardCreditsOnce(match);
    }

    /** Applies Elo updates once while locking both rating rows in deterministic order. */
    private void applyRatingsOnce(Match match, Challenge challenge) {
        if (match.getRatingAppliedAt() != null) {
            return;
        }

        UUID playerOneId = challenge.getChallengerUser().getId();
        UUID playerTwoId = challenge.getChallengedUser().getId();
        List<UUID> orderedPlayerIds = List.of(playerOneId, playerTwoId).stream()
                .sorted(Comparator.comparing(UUID::toString))
                .toList();

        PlayerRating firstLockedRating = playerRatingRepository.findByUserIdForUpdate(orderedPlayerIds.getFirst())
                .orElseThrow(() -> new IllegalStateException("Player rating not found."));
        PlayerRating secondLockedRating = playerRatingRepository.findByUserIdForUpdate(orderedPlayerIds.getLast())
                .orElseThrow(() -> new IllegalStateException("Player rating not found."));

        PlayerRating playerOneRating = playerOneId.equals(orderedPlayerIds.getFirst())
                ? firstLockedRating
                : secondLockedRating;
        PlayerRating playerTwoRating = playerTwoId.equals(orderedPlayerIds.getFirst())
                ? firstLockedRating
                : secondLockedRating;

        double playerOneScore = scoreForPlayerOne(match.getResult());
        double playerTwoScore = 1.0 - playerOneScore;
        int playerOneMmr = playerOneRating.getMmr();
        int playerTwoMmr = playerTwoRating.getMmr();

        playerOneRating.setMmr(EloRatingCalculator.calculateNewRating(
                playerOneMmr,
                playerTwoMmr,
                playerOneScore,
                matchmakingProperties.getKFactor()
        ));
        playerTwoRating.setMmr(EloRatingCalculator.calculateNewRating(
                playerTwoMmr,
                playerOneMmr,
                playerTwoScore,
                matchmakingProperties.getKFactor()
        ));
        match.setRatingAppliedAt(LocalDateTime.now());
    }

    /** Converts the stored outcome into the score used by the Elo formula. */
    private double scoreForPlayerOne(MatchResult result) {
        return switch (result) {
            case PLAYER_ONE_WIN -> 1.0;
            case PLAYER_TWO_WIN -> 0.0;
            case DRAW -> 0.5;
        };
    }

    /** Resolves the winning participant from the fixed player positions in the result. */
    private it.echoeswar.management.user.entity.User resolveWinner(
            Challenge challenge,
            MatchResult result
    ) {
        return switch (result) {
            case PLAYER_ONE_WIN -> challenge.getChallengerUser();
            case PLAYER_TWO_WIN -> challenge.getChallengedUser();
            case DRAW -> null;
        };
    }

    /** Records a terminal failure without overwriting an already completed match. */
    private void failExecution(Long matchId, RuntimeException exception) {
        Match match = matchRepository.findByIdForUpdateWithChallenge(matchId).orElse(null);
        if (match == null || match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.FAILED) {
            return;
        }

        match.setStatus(MatchStatus.FAILED);
        match.setFailureReason(failureReason(exception));
        match.setEndedAt(LocalDateTime.now());
    }

    /** Produces a stable diagnostic message even when an exception has no message. */
    private String failureReason(RuntimeException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank()
                ? exception.getClass().getSimpleName()
                : message;
    }
}
