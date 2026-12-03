package it.echoeswar.management.game.simulator;

import it.echoeswar.management.credit.service.MatchCreditRewardService;
import it.echoeswar.management.game.config.MatchmakingProperties;
import it.echoeswar.management.game.entity.Challenge;
import it.echoeswar.management.game.entity.Match;
import it.echoeswar.management.game.enumerated.MatchResult;
import it.echoeswar.management.game.enumerated.MatchStatus;
import it.echoeswar.management.game.repository.MatchRepository;
import it.echoeswar.management.game.repository.PlayerRatingRepository;
import it.echoeswar.management.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.support.TransactionTemplate;

import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MatchExecutionServiceTest {

    private static final Long MATCH_ID = 42L;
    private static final UUID PLAYER_ONE_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID PLAYER_TWO_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @Mock
    private MatchRepository matchRepository;
    @Mock
    private PlayerRatingRepository playerRatingRepository;
    @Mock
    private MatchmakingProperties matchmakingProperties;
    @Mock
    private SimulationService simulationService;
    @Mock
    private TransactionTemplate transactionTemplate;
    @Mock
    private MatchCreditRewardService matchCreditRewardService;

    @InjectMocks
    private MatchExecutionService matchExecutionService;

    @Test
    void completeExecutionAwardsCreditsForTheCompletedMatch() throws ReflectiveOperationException {
        User playerOne = User.builder().id(PLAYER_ONE_ID).build();
        User playerTwo = User.builder().id(PLAYER_TWO_ID).build();
        Challenge challenge = Challenge.builder()
                .challengerUser(playerOne)
                .challengedUser(playerTwo)
                .build();
        Match match = Match.builder()
                .id(MATCH_ID)
                .challenge(challenge)
                .status(MatchStatus.RUNNING)
                .ratingAppliedAt(LocalDateTime.now())
                .build();
        SimulationResult simulationResult = new SimulationResult(
                MatchResult.PLAYER_ONE_WIN,
                10,
                0,
                7,
                null,
                "test-engine"
        );
        when(matchRepository.findByIdForUpdateWithChallenge(MATCH_ID)).thenReturn(Optional.of(match));

        invokeCompleteExecution(simulationResult);

        verify(matchCreditRewardService).awardCreditsOnce(match);
        assertEquals(MatchStatus.COMPLETED, match.getStatus());
        assertEquals(MatchResult.PLAYER_ONE_WIN, match.getResult());
        assertSame(playerOne, match.getWinnerUser());
    }

    private void invokeCompleteExecution(SimulationResult simulationResult) throws ReflectiveOperationException {
        Method completeExecution = MatchExecutionService.class.getDeclaredMethod(
                "completeExecution",
                Long.class,
                SimulationResult.class
        );
        completeExecution.setAccessible(true);
        completeExecution.invoke(matchExecutionService, MATCH_ID, simulationResult);
    }
}
