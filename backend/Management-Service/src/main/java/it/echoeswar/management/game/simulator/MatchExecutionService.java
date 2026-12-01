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
    private final TransactionTemplate transactionTemplate;

    /**
     * Starts the asynchronous execution of a match already confirmed by the matchmaking commit.
     */
    @Async("matchExecutionExecutor")
    public void executeAsync(Long matchId) {
        try {
            JsonNode inputSnapshot = transactionTemplate.execute(
                    transactionStatus -> claimExecution(matchId)
            );
            if (inputSnapshot == null) {
                return;
            }

            // The engine is invoked outside any database transaction.
            SimulationResult simulationResult = simulationService.simulate(inputSnapshot);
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
        matchCreditRewardService.awardCreditsOnce(match);
    }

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

    private double scoreForPlayerOne(MatchResult result) {
        return switch (result) {
            case PLAYER_ONE_WIN -> 1.0;
            case PLAYER_TWO_WIN -> 0.0;
            case DRAW -> 0.5;
        };
    }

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

    private void failExecution(Long matchId, RuntimeException exception) {
        Match match = matchRepository.findByIdForUpdateWithChallenge(matchId).orElse(null);
        if (match == null || match.getStatus() == MatchStatus.COMPLETED || match.getStatus() == MatchStatus.FAILED) {
            return;
        }

        match.setStatus(MatchStatus.FAILED);
        match.setFailureReason(failureReason(exception));
        match.setEndedAt(LocalDateTime.now());
    }

    private String failureReason(RuntimeException exception) {
        String message = exception.getMessage();
        return message == null || message.isBlank()
                ? exception.getClass().getSimpleName()
                : message;
    }
}
